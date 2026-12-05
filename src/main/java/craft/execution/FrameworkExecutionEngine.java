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
import java.util.Properties;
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
        settings.validate();Objects.requireNonNull(tests,"tests");
        Path reportRoot=projectRoot.resolve(settings.reporting().testNgReportPath()).normalize();
        ArtifactRetentionCleaner.removeExpiredCompletedRuns(reportRoot,settings.getInt("ArtifactRetentionDays",0),Instant.now());
        Instant started=Instant.now();String id=executionId(started);
        Path reportDir=reportRoot.resolve(id);
        List<WorkItem> work=new ArrayList<>();
        for(var test:tests){List<GeneralDataRecord> selected=selectIterations(test);
            if(selected.isEmpty())throw new RunManagerException("IterationMode selected no General_Data rows for TestCase '"+test.runManagerEntry().testCase()+"' at Run Manager Excel row "+test.runManagerEntry().sourceRowNumber());
            for(var data:selected)work.add(new WorkItem(test,data));}
        try{Files.createDirectories(reportDir);}catch(IOException e){throw new IllegalStateException("Cannot create execution report directory '"+reportDir+"'",e);}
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
        writeRunArtifacts(summary);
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
            catch(InterruptedException e){futures.forEach(f->f.cancel(true));attemptRunner.cancelActive();Thread.currentThread().interrupt();throw new IllegalStateException("Interrupted while waiting for CRAFT execution workers",e);}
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
            try{if(!pool.awaitTermination(60,TimeUnit.SECONDS)){pool.shutdownNow();attemptRunner.cancelActive();if(!pool.awaitTermination(30,TimeUnit.SECONDS))log.error("CRAFT execution workers did not terminate after cancellation");}}
            catch(InterruptedException e){pool.shutdownNow();attemptRunner.cancelActive();Thread.currentThread().interrupt();}
        }
    }

    private IterationResult runIteration(WorkItem item,String id,Path reportDir){
        Instant started=Instant.now();int maxRetries=settings.getInt("RetryAttempts",0);List<AttemptResult> attempts=new ArrayList<>();
        for(int number=1;number<=maxRetries+1;number++){
            AttemptResult result;
            try{result=attemptRunner.run(item.test(),item.data(),number,id,reportDir);}
            catch(RuntimeException|AssertionError error){Instant now=Instant.now();var entry=item.test().runManagerEntry();
                String message=redact(safeMessage(error),item.data());
                Step step=new Step(id,entry.testScenario(),entry.testCase(),"__attempt__","FAIL",now,now,number,
                        entry.browser().orElse(settings.browser().defaultBrowser()),entry.executionMode().orElse(settings.execution().defaultExecutionMode()),
                        Thread.currentThread().getName(),message,redactedStack(error,item.data()),"");
                result=new AttemptResult(number,false,now,now,step.browser(),step.executionMode(),step.worker(),"",List.of(step));}
            attempts.add(result);
            if(result.passed())break;
        }
        String status=attempts.get(attempts.size()-1).passed()?"PASS":"FAIL";
        IterationResult result=new IterationResult(item.test().runManagerEntry().testScenario(),item.test().runManagerEntry().testCase(),
                item.test().runManagerEntry().sourceRowNumber(),item.test().runManagerEntry().testInstance().orElse(""),item.data().rawIteration(),
                item.data().rawSubIteration(),status,started,Instant.now(),attempts.size(),List.copyOf(attempts),"");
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
            return new IterationResult(result.scenario(),result.testCase(),result.runManagerRow(),result.testInstance(),result.iteration(),result.subIteration(),result.status(),result.startedAt(),result.endedAt(),result.attemptCount(),result.attempts(),reportDir.relativize(dest).toString().replace('\\','/'));
        }catch(RuntimeException e){String message=redact(safeMessage(e),item.data());String trace=redactedStack(e,item.data());
            log.error("DataSheet Log persistence failed for '{}' at Run Manager row {}: {}",result.testCase(),result.runManagerRow(),message);
            List<AttemptResult> updated=new ArrayList<>(result.attempts());AttemptResult last=updated.remove(updated.size()-1);Instant now=Instant.now();
            Step failure=new Step(id,result.scenario(),result.testCase(),"__datasheet_log__","FAIL",now,now,last.number(),last.browser(),last.executionMode(),last.worker(),message,trace,"");
            List<Step> steps=new ArrayList<>(last.steps());steps.add(failure);updated.add(new AttemptResult(last.number(),false,last.startedAt(),now,last.browser(),last.executionMode(),last.worker(),last.sessionId(),steps));
            return new IterationResult(result.scenario(),result.testCase(),result.runManagerRow(),result.testInstance(),result.iteration(),result.subIteration(),"FAIL",result.startedAt(),now,result.attemptCount(),updated,"");}
    }

    private IterationResult infrastructureFailure(WorkItem item,String id,Throwable cause){
        Instant now=Instant.now();String message=cause==null?"Worker failed":redact(safeMessage(cause),item.data());
        Step step=new Step(id,item.test().runManagerEntry().testScenario(),item.test().runManagerEntry().testCase(),"__worker__","FAIL",now,now,1,
                item.test().runManagerEntry().browser().orElse(settings.browser().defaultBrowser()),item.test().runManagerEntry().executionMode().orElse(settings.execution().defaultExecutionMode()),
                Thread.currentThread().getName(),message,cause==null?"":redactedStack(cause,item.data()),"");
        AttemptResult attempt=new AttemptResult(1,false,now,now,step.browser(),step.executionMode(),step.worker(),"",List.of(step));
        return new IterationResult(item.test().runManagerEntry().testScenario(),item.test().runManagerEntry().testCase(),item.test().runManagerEntry().sourceRowNumber(),
                item.test().runManagerEntry().testInstance().orElse(""),item.data().rawIteration(),item.data().rawSubIteration(),"FAIL",now,now,1,List.of(attempt),"");
    }

    private List<GeneralDataRecord> selectIterations(ResolvedTestCaseData test){
        List<GeneralDataRecord> all=test.generalDataRecords();String mode=test.runManagerEntry().iterationMode().orElse("RUN_ALL_ITERATIONS").toUpperCase(java.util.Locale.ROOT);
        return switch(mode){
            case "RUN_ALL_ITERATIONS"->all;
            case "RUN_ONE_ITERATION_ONLY"->all.stream().limit(1).toList();
            case "RUN_RANGE_OF_ITERATIONS"->{int end=test.runManagerEntry().endIteration().orElse(Integer.MAX_VALUE);for(var row:all)if(row.iteration().isEmpty())throw new RunManagerException("RUN_RANGE_OF_ITERATIONS requires a numeric Iteration at General_Data Excel row "+row.sourceRowNumber()+" for TestCase '"+test.runManagerEntry().testCase()+"' (Run Manager Excel row "+test.runManagerEntry().sourceRowNumber()+")");yield all.stream().filter(r->r.iteration().getAsInt()<=end).toList();}
            default->throw new RunManagerException("Unsupported IterationMode '"+mode+"' at Run Manager Excel row "+test.runManagerEntry().sourceRowNumber());
        };
    }

    private void writeReports(Summary s){try{
        if(settings.reporting().htmlReport())Files.writeString(s.reportDirectory().resolve("craft-report.html"),html(s),StandardCharsets.UTF_8);
        if(settings.reporting().excelReport())writeExcel(s,s.reportDirectory().resolve("craft-report.xlsx"));
    }catch(IOException e){throw new IllegalStateException("Failed to persist execution report '"+s.reportDirectory()+"'",e);}}

    private void writeRunArtifacts(Summary s){
        Properties metadata=new Properties();metadata.setProperty("executionId",s.executionId());metadata.setProperty("startedAt",s.startedAt().toString());
        metadata.setProperty("endedAt",s.endedAt().toString());metadata.setProperty("durationMillis",Long.toString(s.duration().toMillis()));
        metadata.setProperty("testCases",Integer.toString(s.testCases()));metadata.setProperty("iterations",Integer.toString(s.iterations()));
        metadata.setProperty("passed",Integer.toString(s.passed()));metadata.setProperty("failed",Integer.toString(s.failed()));
        metadata.setProperty("skippedKeywordSteps",Integer.toString(s.skipped()));metadata.setProperty("retriedIterations",Integer.toString(s.retried()));
        metadata.setProperty("executionEnvironment",settings.execution().executionEnvironment().orElse("unspecified"));
        StringBuilder events=new StringBuilder("CRAFT execution ").append(s.executionId()).append('\n').append("Started: ").append(s.startedAt()).append(" Ended: ").append(s.endedAt()).append('\n');
        int n=0;
        for(IterationResult iteration:s.iterationResults()){
            String prefix="iteration."+(++n)+".";
            metadata.setProperty(prefix+"scenario",iteration.scenario());metadata.setProperty(prefix+"testCase",iteration.testCase());
            metadata.setProperty(prefix+"runManagerRow",Integer.toString(iteration.runManagerRow()));metadata.setProperty(prefix+"testInstance",iteration.testInstance());
            metadata.setProperty(prefix+"iteration",iteration.iteration());metadata.setProperty(prefix+"subIteration",iteration.subIteration());
            metadata.setProperty(prefix+"status",iteration.status());metadata.setProperty(prefix+"attemptCount",Integer.toString(iteration.attemptCount()));
            AttemptResult last=iteration.attempts().get(iteration.attempts().size()-1);metadata.setProperty(prefix+"browser",last.browser());metadata.setProperty(prefix+"executionMode",last.executionMode());
            events.append("row=").append(iteration.runManagerRow()).append(" test=").append(iteration.scenario()).append('/').append(iteration.testCase())
                    .append(" instance=").append(iteration.testInstance()).append(" iteration=").append(iteration.iteration()).append('/').append(iteration.subIteration())
                    .append(" status=").append(iteration.status()).append(" attempts=").append(iteration.attemptCount()).append('\n');
            for(AttemptResult attempt:iteration.attempts())for(Step step:attempt.steps())events.append("  attempt=").append(attempt.number()).append(" keyword=").append(step.keyword()).append(" status=").append(step.status()).append('\n');
        }
        try{Files.createDirectories(s.reportDirectory());try(OutputStream out=Files.newOutputStream(s.reportDirectory().resolve("execution-metadata.properties"))){metadata.store(out,"CRAFT execution metadata");}
            Files.writeString(s.reportDirectory().resolve("execution.log"),events.toString(),StandardCharsets.UTF_8);}
        catch(IOException e){throw new IllegalStateException("Failed to persist execution metadata under '"+s.reportDirectory()+"'",e);}
    }

    private String html(Summary s){StringBuilder b=new StringBuilder("<!doctype html><meta charset='utf-8'><title>CRAFT execution report</title><style>body{font:15px system-ui;margin:2rem;color:#17202a}table{border-collapse:collapse;width:100%;margin:1rem 0}th,td{padding:.5rem;border:1px solid #ccd1d1;text-align:left;vertical-align:top}.PASS{color:#196f3d}.FAIL{color:#922b21}.SKIP{color:#7d6608}pre{white-space:pre-wrap;max-width:70rem}</style><h1>CRAFT execution report</h1>");
        b.append("<p>Execution ID: ").append(escape(s.executionId())).append("</p><p>Started: ").append(s.startedAt()).append(" · Ended: ").append(s.endedAt()).append(" · Test cases: ").append(s.testCases()).append(" · Iterations: ").append(s.iterations()).append(" · Passed: ").append(s.passed()).append(" · Failed: ").append(s.failed()).append(" · Skipped keyword steps: ").append(s.skipped()).append(" · Retried iterations: ").append(s.retried()).append(" · Environment: ").append(escape(settings.execution().executionEnvironment().orElse("unspecified"))).append(" · Duration: ").append(s.duration().toMillis()).append(" ms</p><h2>Scenario and test case results</h2><table><tr><th>Scenario</th><th>Test case</th><th>Run Manager row</th><th>Test instance</th><th>Iteration</th><th>Sub-iteration</th><th>Status</th><th>Attempts</th><th>Browser / mode</th><th>Environment</th><th>Worker</th></tr>");
        for(IterationResult i:s.iterationResults()){AttemptResult last=i.attempts().get(i.attempts().size()-1);b.append("<tr><td>").append(escape(i.scenario())).append("</td><td>").append(escape(i.testCase())).append("</td><td>").append(i.runManagerRow()).append("</td><td>").append(escape(i.testInstance())).append("</td><td>").append(escape(i.iteration())).append("</td><td>").append(escape(i.subIteration())).append("</td><td class='").append(i.status()).append("'>").append(i.status()).append("</td><td>").append(i.attemptCount()).append("</td><td>").append(escape(last.browser()+" / "+last.executionMode())).append("</td><td>").append(escape(settings.execution().executionEnvironment().orElse("unspecified"))).append("</td><td>").append(escape(last.worker())).append("</td></tr>");}
        b.append("</table><h2>Keyword execution and retry history</h2><table><tr><th>Scenario / Run Manager row</th><th>Test case / instance</th><th>Iteration / sub-iteration</th><th>Attempt</th><th>Keyword</th><th>Status</th><th>Started</th><th>Ended</th><th>Duration</th><th>Screenshot</th><th>Failure details</th></tr>");
        for(IterationResult i:s.iterationResults())for(AttemptResult a:i.attempts())for(Step x:a.steps()){b.append("<tr><td>").append(escape(i.scenario())).append(" / ").append(i.runManagerRow()).append("</td><td>").append(escape(x.testCase()+" / "+i.testInstance())).append("</td><td>").append(escape(i.iteration()+" / "+i.subIteration())).append("</td><td>").append(x.attempt()).append("</td><td>").append(escape(x.keyword())).append("</td><td class='").append(x.status()).append("'>").append(x.status()).append("</td><td>").append(x.startedAt()).append("</td><td>").append(x.endedAt()).append("</td><td>").append(Duration.between(x.startedAt(),x.endedAt()).toMillis()).append(" ms</td><td>");if(!x.screenshot().isBlank())b.append("<a href='").append(escape(x.screenshot())).append("'>open</a>");b.append("</td><td>").append(escape(x.message()));if(!x.stackTrace().isBlank())b.append("<details><summary>Stack trace</summary><pre>").append(escape(x.stackTrace())).append("</pre></details>");b.append("</td></tr>");}
        return b.append("</table>").toString();}

    private void writeExcel(Summary s,Path path)throws IOException{try(XSSFWorkbook wb=new XSSFWorkbook()){
        var summary=wb.createSheet("Summary");writeRow(summary,0,new String[]{"ExecutionId","StartedAt","EndedAt","TestCases","Iterations","Passed","Failed","SkippedKeywordSteps","RetriedIterations","ExecutionEnvironment","DurationMs"});
        writeRow(summary,1,new String[]{s.executionId(),s.startedAt().toString(),s.endedAt().toString(),""+s.testCases(),""+s.iterations(),""+s.passed(),""+s.failed(),""+s.skipped(),""+s.retried(),settings.execution().executionEnvironment().orElse("unspecified"),""+s.duration().toMillis()});
        var scenarios=wb.createSheet("Scenarios");writeRow(scenarios,0,new String[]{"Scenario","TestCase","RunManagerRow","TestInstance","Iteration","SubIteration","Status","AttemptCount","StartedAt","EndedAt","Browser","ExecutionMode","Worker","DataSheetLogCopy"});
        var keywords=wb.createSheet("Keywords");writeRow(keywords,0,new String[]{"Scenario","RunManagerRow","TestCase","TestInstance","Iteration","SubIteration","Attempt","Keyword","Status","StartedAt","EndedAt","DurationMs","Browser","ExecutionMode","Worker","Screenshot","FailureMessage","StackTrace"});
        var failures=wb.createSheet("Failures");writeRow(failures,0,new String[]{"Scenario","TestCase","Attempt","Keyword","FailureMessage","StackTrace","Screenshot"});int sr=1,kr=1,fr=1;
        for(IterationResult i:s.iterationResults()){AttemptResult last=i.attempts().get(i.attempts().size()-1);writeRow(scenarios,sr++,new String[]{i.scenario(),i.testCase(),""+i.runManagerRow(),i.testInstance(),i.iteration(),i.subIteration(),i.status(),""+i.attemptCount(),i.startedAt().toString(),i.endedAt().toString(),last.browser(),last.executionMode(),last.worker(),i.logCopy()});
            for(AttemptResult a:i.attempts())for(Step x:a.steps()){writeRow(keywords,kr++,new String[]{x.scenario(),""+i.runManagerRow(),x.testCase(),i.testInstance(),i.iteration(),i.subIteration(),""+x.attempt(),x.keyword(),x.status(),x.startedAt().toString(),x.endedAt().toString(),""+Duration.between(x.startedAt(),x.endedAt()).toMillis(),x.browser(),x.executionMode(),x.worker(),x.screenshot(),x.message(),x.stackTrace()});if(x.status().equals("FAIL"))writeRow(failures,fr++,new String[]{x.scenario(),x.testCase(),""+x.attempt(),x.keyword(),x.message(),x.stackTrace(),x.screenshot()});}}
        try(OutputStream out=Files.newOutputStream(path)){wb.write(out);}
    }}

    private static void writeRow(org.apache.poi.ss.usermodel.Sheet sheet,int index,String[] values){var row=sheet.createRow(index);for(int c=0;c<values.length;c++)row.createCell(c).setCellValue(values[c]);}
    private static String executionId(Instant at){return DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss.SSS'Z'").withZone(ZoneOffset.UTC).format(at)+"-"+UUID.randomUUID();}
    private String redactedStack(Throwable error,GeneralDataRecord data){var w=new java.io.StringWriter();error.printStackTrace(new java.io.PrintWriter(w));return redact(w.toString(),data);}
    private String redact(String text,GeneralDataRecord data){String safe=text;
        for(var entry:data.values().entrySet())if(Settings.isSensitiveKey(entry.getKey())&&entry.getValue()!=null&&!entry.getValue().isBlank())safe=safe.replace(entry.getValue(),"[REDACTED]");
        var auth=settings.authentication();
        for(var value:List.of(auth.username().orElse(""),auth.password().orElse(""),auth.domain().orElse(""),settings.alm().almUserId().orElse(""),settings.alm().almUserPassword().orElse("")))if(!value.isBlank())safe=safe.replace(value,"[REDACTED]");
        return safe;
    }
    private static String safeMessage(Throwable error){return error.getMessage()==null?error.getClass().getSimpleName():error.getMessage();}
    private static String safe(String s){return s.replaceAll("[^A-Za-z0-9._-]","_");}
    private static String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");}

    private record WorkItem(ResolvedTestCaseData test,GeneralDataRecord data){}
    public record Step(String executionId,String scenario,String testCase,String keyword,String status,Instant startedAt,Instant endedAt,
            int attempt,String browser,String executionMode,String worker,String message,String stackTrace,String screenshot){}
    public record AttemptResult(int number,boolean passed,Instant startedAt,Instant endedAt,String browser,String executionMode,
            String worker,String sessionId,List<Step> steps){public AttemptResult{steps=List.copyOf(steps);}}
    public record IterationResult(String scenario,String testCase,int runManagerRow,String testInstance,String iteration,String subIteration,String status,Instant startedAt,
            Instant endedAt,int attemptCount,List<AttemptResult> attempts,String logCopy){
        public IterationResult{testInstance=Objects.requireNonNullElse(testInstance,"");subIteration=Objects.requireNonNullElse(subIteration,"");attempts=List.copyOf(attempts);}
        public IterationResult(String scenario,String testCase,int runManagerRow,String iteration,String status,Instant startedAt,Instant endedAt,int attemptCount,List<AttemptResult> attempts,String logCopy){this(scenario,testCase,runManagerRow,"",iteration,"",status,startedAt,endedAt,attemptCount,attempts,logCopy);}
    }
    public record Summary(String executionId,int scenarios,int iterations,int passed,int failed,int skipped,Instant startedAt,Instant endedAt,
            Duration duration,List<IterationResult> iterationResults,List<Step> steps,Path reportDirectory){
        public Summary{iterationResults=List.copyOf(iterationResults);steps=List.copyOf(steps);}
        public int testCases(){return scenarios;}
        public int retried(){return (int)iterationResults.stream().filter(i->i.attemptCount()>1).count();}
    }
}
