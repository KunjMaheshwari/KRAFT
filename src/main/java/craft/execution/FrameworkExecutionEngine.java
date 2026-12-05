package craft.execution;

import craft.config.Settings;
import craft.data.DataSheetLogWriter;
import craft.data.GeneralDataRecord;
import craft.data.LogRecord;
import craft.execution.model.ResolvedTestCaseData;
import craft.integration.IntegrationAdapter;
import craft.integration.IntegrationCoordinator;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Orchestrates isolated Excel-driven iterations, retries, aggregation, and unique run reports. */
public final class FrameworkExecutionEngine {
    private static final Logger log=LoggerFactory.getLogger(FrameworkExecutionEngine.class);
    private final Path projectRoot;
    private final Settings settings;
    private final AttemptRunner attemptRunner;
    private final IntegrationCoordinator integrations;

    public FrameworkExecutionEngine(Path projectRoot,Settings settings){this(projectRoot,settings,new SeleniumAttemptRunner(projectRoot,settings),List.of());}
    public FrameworkExecutionEngine(Path projectRoot,Settings settings,AttemptRunner attemptRunner){this(projectRoot,settings,attemptRunner,List.of());}
    public FrameworkExecutionEngine(Path projectRoot,Settings settings,AttemptRunner attemptRunner,List<IntegrationAdapter> integrations){
        this.projectRoot=projectRoot.toAbsolutePath().normalize();this.settings=Objects.requireNonNull(settings);
        this.attemptRunner=Objects.requireNonNull(attemptRunner);
        this.integrations=new IntegrationCoordinator(integrations);
    }

    public Summary execute(List<ResolvedTestCaseData> tests){
        settings.validate();Objects.requireNonNull(tests,"tests");Instant started=Instant.now();String id=executionId(started);
        Path reportDir=projectRoot.resolve(settings.reporting().testNgReportPath()).resolve(id);
        try{Files.createDirectories(reportDir);}catch(IOException e){throw new IllegalStateException("Cannot create execution report directory '"+reportDir+"'",e);}
        List<WorkItem> work=new ArrayList<>();
        for(var test:tests){List<GeneralDataRecord> selected=selectIterations(test);
            if(selected.isEmpty())throw new RunManagerException("IterationMode selected no General_Data rows for TestCase '"+test.runManagerEntry().testCase()+"' at Run Manager Excel row "+test.runManagerEntry().sourceRowNumber());
            for(var data:selected)work.add(new WorkItem(test,data));}
        List<IterationResult> iterations=executeWork(work,id,reportDir);
        List<Step> steps=iterations.stream().flatMap(i->i.attempts().stream()).flatMap(a->a.steps().stream()).toList();
        int passed=(int)iterations.stream().filter(i->i.status().equals("PASS")).count();
        int failed=(int)iterations.stream().filter(i->i.status().equals("FAIL")).count();
        int skipped=(int)steps.stream().filter(s->s.status().equals("SKIP")).count();
        Instant ended=Instant.now();
        Summary summary=new Summary(id,tests.size(),work.size(),passed,failed,skipped,started,ended,Duration.between(started,ended),
                List.copyOf(iterations),steps,reportDir);
        writeReports(summary);
        this.integrations.publishEnabled(settings,summary);
        log.info("Execution {} complete: selected scenarios={}, iterations={}, passed={}, failed={}, skipped={}, duration={}ms; report={}",
                id,summary.scenarios(),summary.iterations(),passed,failed,skipped,summary.duration().toMillis(),reportDir);
        return summary;
    }

    private List<IterationResult> executeWork(List<WorkItem> work,String id,Path reportDir){
        boolean parallel=settings.getBoolean("ParallelExecution",false)&&settings.allocator().numberOfThreads()>1;
        if(!parallel){List<IterationResult> results=new ArrayList<>();for(WorkItem item:work)results.add(runIteration(item,id,reportDir));return List.copyOf(results);}
        ExecutorService pool=Executors.newFixedThreadPool(settings.allocator().numberOfThreads(),r->{Thread t=new Thread(r,"craft-worker-"+UUID.randomUUID().toString().substring(0,8));t.setDaemon(false);return t;});
        try{
            List<Future<IterationResult>> futures=new ArrayList<>();
            for(WorkItem item:work)futures.add(pool.submit(()->runIteration(item,id,reportDir)));
            List<IterationResult> results=new ArrayList<>();
            for(int i=0;i<futures.size();i++)try{results.add(futures.get(i).get());}
            catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException("Interrupted while waiting for CRAFT execution workers",e);}
            catch(ExecutionException e){
                Throwable cause=e.getCause();
                if(cause instanceof VirtualMachineError fatal)throw fatal;
                if(cause instanceof ThreadDeath fatal)throw fatal;
                if(cause instanceof LinkageError fatal)throw fatal;
                results.add(infrastructureFailure(work.get(i),id,cause));
            }
            return List.copyOf(results);
        }finally{
            pool.shutdown();
            try{if(!pool.awaitTermination(60,TimeUnit.SECONDS)){pool.shutdownNow();if(!pool.awaitTermination(30,TimeUnit.SECONDS))log.error("CRAFT execution workers did not terminate after cancellation");}}
            catch(InterruptedException e){pool.shutdownNow();Thread.currentThread().interrupt();}
        }
    }

    private IterationResult runIteration(WorkItem item,String id,Path reportDir){
        Instant started=Instant.now();int maxRetries=settings.getInt("RetryAttempts",0);List<AttemptResult> attempts=new ArrayList<>();
        for(int number=1;number<=maxRetries+1;number++){
            AttemptResult result;
            try{result=attemptRunner.run(item.test(),item.data(),number,id,reportDir);}
            catch(RuntimeException|AssertionError error){Instant now=Instant.now();var entry=item.test().runManagerEntry();
                Step step=new Step(id,entry.testScenario(),entry.testCase(),"__attempt__","FAIL",now,now,number,
                        entry.browser().orElse(settings.browser().defaultBrowser()),entry.executionMode().orElse(settings.execution().defaultExecutionMode()),
                        Thread.currentThread().getName(),error.getMessage()==null?error.getClass().getSimpleName():error.getMessage(),stack(error),"");
                result=new AttemptResult(number,false,now,now,step.browser(),step.executionMode(),step.worker(),"",List.of(step));}
            attempts.add(result);
            if(result.passed())break;
        }
        String status=attempts.get(attempts.size()-1).passed()?"PASS":"FAIL";
        IterationResult result=new IterationResult(item.test().runManagerEntry().testScenario(),item.test().runManagerEntry().testCase(),
                item.test().runManagerEntry().sourceRowNumber(),item.data().rawIteration(),status,started,Instant.now(),
                attempts.size(),List.copyOf(attempts),"");
        if(settings.getBoolean("WriteDataSheetLog",false))return writeIterationLog(item,id,reportDir,result);
        return result;
    }

    private IterationResult writeIterationLog(WorkItem item,String id,Path reportDir,IterationResult result){
        try{
            List<LogRecord> rows=new ArrayList<>();int n=1;
            for(AttemptResult a:result.attempts())for(Step s:a.steps())rows.add(new LogRecord(n++,s.testCase(),s.keyword(),
                    "attempt="+s.attempt()+" status="+s.status()+(s.message().isBlank()?"":" reason="+s.message()),java.util.Map.of()));
            String filename=item.test().dataSheetPath().getFileName().toString();int dot=filename.lastIndexOf('.');String suffix=dot<0?".xlsx":filename.substring(dot);
            Path dest=reportDir.resolve("datasheets").resolve(safe(result.scenario())).resolve(safe(result.testCase())+"-row"+result.runManagerRow()+"-data-row"+item.data().sourceRowNumber()+"-iteration"+safe(result.iteration())+suffix);
            new DataSheetLogWriter().writeCopy(item.test().dataSheetPath(),dest,rows);
            return new IterationResult(result.scenario(),result.testCase(),result.runManagerRow(),result.iteration(),result.status(),result.startedAt(),result.endedAt(),result.attemptCount(),result.attempts(),reportDir.relativize(dest).toString().replace('\\','/'));
        }catch(RuntimeException e){log.error("DataSheet Log persistence failed for '{}' at Run Manager row {}",result.testCase(),result.runManagerRow(),e);
            List<AttemptResult> updated=new ArrayList<>(result.attempts());AttemptResult last=updated.remove(updated.size()-1);Instant now=Instant.now();
            Step failure=new Step(id,result.scenario(),result.testCase(),"__datasheet_log__","FAIL",now,now,last.number(),last.browser(),last.executionMode(),last.worker(),e.getMessage()==null?e.getClass().getSimpleName():e.getMessage(),stack(e),"");
            List<Step> steps=new ArrayList<>(last.steps());steps.add(failure);updated.add(new AttemptResult(last.number(),false,last.startedAt(),now,last.browser(),last.executionMode(),last.worker(),last.sessionId(),steps));
            return new IterationResult(result.scenario(),result.testCase(),result.runManagerRow(),result.iteration(),"FAIL",result.startedAt(),now,result.attemptCount(),updated,"");}
    }

    private IterationResult infrastructureFailure(WorkItem item,String id,Throwable cause){
        Instant now=Instant.now();String message=cause==null?"Worker failed":String.valueOf(cause.getMessage());
        Step step=new Step(id,item.test().runManagerEntry().testScenario(),item.test().runManagerEntry().testCase(),"__worker__","FAIL",now,now,1,
                item.test().runManagerEntry().browser().orElse(settings.browser().defaultBrowser()),item.test().runManagerEntry().executionMode().orElse(settings.execution().defaultExecutionMode()),
                Thread.currentThread().getName(),message,cause==null?"":stack(cause),"");
        AttemptResult attempt=new AttemptResult(1,false,now,now,step.browser(),step.executionMode(),step.worker(),"",List.of(step));
        return new IterationResult(item.test().runManagerEntry().testScenario(),item.test().runManagerEntry().testCase(),item.test().runManagerEntry().sourceRowNumber(),
                item.data().rawIteration(),"FAIL",now,now,1,List.of(attempt),"");
    }

    private List<GeneralDataRecord> selectIterations(ResolvedTestCaseData test){
        List<GeneralDataRecord> all=test.generalDataRecords();String mode=test.runManagerEntry().iterationMode().orElse("RUN_ALL_ITERATIONS").toUpperCase(java.util.Locale.ROOT);
        return switch(mode){
            case "RUN_ALL_ITERATIONS"->all;
            case "RUN_ONE_ITERATION_ONLY"->all.stream().limit(1).toList();
            case "RUN_RANGE_OF_ITERATIONS"->{int end=test.runManagerEntry().endIteration().orElse(Integer.MAX_VALUE);yield all.stream().filter(r->r.iteration().isEmpty()||r.iteration().getAsInt()<=end).toList();}
            default->throw new RunManagerException("Unsupported IterationMode '"+mode+"' at Run Manager Excel row "+test.runManagerEntry().sourceRowNumber());
        };
    }

    private void writeReports(Summary s){try{
        if(settings.reporting().htmlReport())Files.writeString(s.reportDirectory().resolve("craft-report.html"),html(s),StandardCharsets.UTF_8);
        if(settings.reporting().excelReport())writeExcel(s,s.reportDirectory().resolve("craft-report.xlsx"));
    }catch(IOException e){throw new IllegalStateException("Failed to persist execution report '"+s.reportDirectory()+"'",e);}}

    private String html(Summary s){StringBuilder b=new StringBuilder("<!doctype html><meta charset='utf-8'><title>CRAFT execution report</title><style>body{font:15px system-ui;margin:2rem;color:#17202a}table{border-collapse:collapse;width:100%;margin:1rem 0}th,td{padding:.5rem;border:1px solid #ccd1d1;text-align:left;vertical-align:top}.PASS{color:#196f3d}.FAIL{color:#922b21}.SKIP{color:#7d6608}pre{white-space:pre-wrap;max-width:70rem}</style><h1>CRAFT execution report</h1>");
        b.append("<p>Execution ID: ").append(escape(s.executionId())).append("</p><p>Started: ").append(s.startedAt()).append(" · Ended: ").append(s.endedAt()).append(" · Scenarios: ").append(s.scenarios()).append(" · Iterations: ").append(s.iterations()).append(" · Passed: ").append(s.passed()).append(" · Failed: ").append(s.failed()).append(" · Skipped steps: ").append(s.skipped()).append(" · Duration: ").append(s.duration().toMillis()).append(" ms</p><h2>Scenario and test case results</h2><table><tr><th>Scenario</th><th>Test case</th><th>Row</th><th>Iteration</th><th>Status</th><th>Attempts</th><th>Browser / mode</th><th>Worker</th></tr>");
        for(IterationResult i:s.iterationResults()){AttemptResult last=i.attempts().get(i.attempts().size()-1);b.append("<tr><td>").append(escape(i.scenario())).append("</td><td>").append(escape(i.testCase())).append("</td><td>").append(i.runManagerRow()).append("</td><td>").append(escape(i.iteration())).append("</td><td class='").append(i.status()).append("'>").append(i.status()).append("</td><td>").append(i.attemptCount()).append("</td><td>").append(escape(last.browser()+" / "+last.executionMode())).append("</td><td>").append(escape(last.worker())).append("</td></tr>");}
        b.append("</table><h2>Keyword execution and retry history</h2><table><tr><th>Test case</th><th>Attempt</th><th>Keyword</th><th>Status</th><th>Started</th><th>Ended</th><th>Duration</th><th>Screenshot</th><th>Failure details</th></tr>");
        for(IterationResult i:s.iterationResults())for(AttemptResult a:i.attempts())for(Step x:a.steps()){b.append("<tr><td>").append(escape(x.testCase())).append("</td><td>").append(x.attempt()).append("</td><td>").append(escape(x.keyword())).append("</td><td class='").append(x.status()).append("'>").append(x.status()).append("</td><td>").append(x.startedAt()).append("</td><td>").append(x.endedAt()).append("</td><td>").append(Duration.between(x.startedAt(),x.endedAt()).toMillis()).append(" ms</td><td>");if(!x.screenshot().isBlank())b.append("<a href='").append(escape(x.screenshot())).append("'>open</a>");b.append("</td><td>").append(escape(x.message()));if(!x.stackTrace().isBlank())b.append("<details><summary>Stack trace</summary><pre>").append(escape(x.stackTrace())).append("</pre></details>");b.append("</td></tr>");}
        return b.append("</table>").toString();}

    private void writeExcel(Summary s,Path path)throws IOException{try(XSSFWorkbook wb=new XSSFWorkbook()){
        var summary=wb.createSheet("Summary");writeRow(summary,0,new String[]{"ExecutionId","StartedAt","EndedAt","Scenarios","Iterations","Passed","Failed","SkippedSteps","DurationMs"});
        writeRow(summary,1,new String[]{s.executionId(),s.startedAt().toString(),s.endedAt().toString(),""+s.scenarios(),""+s.iterations(),""+s.passed(),""+s.failed(),""+s.skipped(),""+s.duration().toMillis()});
        var scenarios=wb.createSheet("Scenarios");writeRow(scenarios,0,new String[]{"Scenario","TestCase","RunManagerRow","Iteration","Status","AttemptCount","StartedAt","EndedAt","Browser","ExecutionMode","Worker","DataSheetLogCopy"});
        var keywords=wb.createSheet("Keywords");writeRow(keywords,0,new String[]{"Scenario","TestCase","Attempt","Keyword","Status","StartedAt","EndedAt","DurationMs","Browser","ExecutionMode","Worker","Screenshot","FailureMessage","StackTrace"});
        var failures=wb.createSheet("Failures");writeRow(failures,0,new String[]{"Scenario","TestCase","Attempt","Keyword","FailureMessage","StackTrace","Screenshot"});int sr=1,kr=1,fr=1;
        for(IterationResult i:s.iterationResults()){AttemptResult last=i.attempts().get(i.attempts().size()-1);writeRow(scenarios,sr++,new String[]{i.scenario(),i.testCase(),""+i.runManagerRow(),i.iteration(),i.status(),""+i.attemptCount(),i.startedAt().toString(),i.endedAt().toString(),last.browser(),last.executionMode(),last.worker(),i.logCopy()});
            for(AttemptResult a:i.attempts())for(Step x:a.steps()){writeRow(keywords,kr++,new String[]{x.scenario(),x.testCase(),""+x.attempt(),x.keyword(),x.status(),x.startedAt().toString(),x.endedAt().toString(),""+Duration.between(x.startedAt(),x.endedAt()).toMillis(),x.browser(),x.executionMode(),x.worker(),x.screenshot(),x.message(),x.stackTrace()});if(x.status().equals("FAIL"))writeRow(failures,fr++,new String[]{x.scenario(),x.testCase(),""+x.attempt(),x.keyword(),x.message(),x.stackTrace(),x.screenshot()});}}
        try(OutputStream out=Files.newOutputStream(path)){wb.write(out);}
    }}

    private static void writeRow(org.apache.poi.ss.usermodel.Sheet sheet,int index,String[] values){var row=sheet.createRow(index);for(int c=0;c<values.length;c++)row.createCell(c).setCellValue(values[c]);}
    private static String executionId(Instant at){return DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss.SSS'Z'").withZone(ZoneOffset.UTC).format(at)+"-"+UUID.randomUUID();}
    private static String stack(Throwable t){var w=new java.io.StringWriter();t.printStackTrace(new java.io.PrintWriter(w));return w.toString();}
    private static String safe(String s){return s.replaceAll("[^A-Za-z0-9._-]","_");}
    private static String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");}

    private record WorkItem(ResolvedTestCaseData test,GeneralDataRecord data){}
    public record Step(String executionId,String scenario,String testCase,String keyword,String status,Instant startedAt,Instant endedAt,
            int attempt,String browser,String executionMode,String worker,String message,String stackTrace,String screenshot){}
    public record AttemptResult(int number,boolean passed,Instant startedAt,Instant endedAt,String browser,String executionMode,
            String worker,String sessionId,List<Step> steps){public AttemptResult{steps=List.copyOf(steps);}}
    public record IterationResult(String scenario,String testCase,int runManagerRow,String iteration,String status,Instant startedAt,
            Instant endedAt,int attemptCount,List<AttemptResult> attempts,String logCopy){public IterationResult{attempts=List.copyOf(attempts);}}
    public record Summary(String executionId,int scenarios,int iterations,int passed,int failed,int skipped,Instant startedAt,Instant endedAt,
            Duration duration,List<IterationResult> iterationResults,List<Step> steps,Path reportDirectory){
        public Summary{iterationResults=List.copyOf(iterationResults);steps=List.copyOf(steps);}
    }
}
