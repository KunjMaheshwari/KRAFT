package craft.execution;

import craft.config.Settings;
import craft.data.GeneralDataRecord;
import craft.driver.CraftDriver;
import craft.driver.WebDriverFactory;
import craft.execution.model.ResolvedTestCaseData;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.HasDownloads;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Browser-backed attempt implementation. Session, test context and artifacts are task-local. */
public final class SeleniumAttemptRunner implements AttemptRunner {
    private static final Logger log=LoggerFactory.getLogger(SeleniumAttemptRunner.class);
    private final Settings settings;
    private final WebDriverFactory drivers;
    private final ConcurrentMap<Thread,WebDriver> activeDrivers = new ConcurrentHashMap<>();
    public SeleniumAttemptRunner(Path projectRoot, Settings settings) {
        Objects.requireNonNull(projectRoot,"projectRoot"); this.settings=Objects.requireNonNull(settings);
        this.drivers=new WebDriverFactory(settings);
    }

    @Override public FrameworkExecutionEngine.AttemptResult run(ResolvedTestCaseData test, GeneralDataRecord data,
            int attempt, String executionId, Path artifactDirectory) {
        Instant started=Instant.now(); String testCase=test.runManagerEntry().testCase();
        String browser=test.runManagerEntry().browser().orElse(settings.browser().defaultBrowser());
        String mode=drivers.isGridExecution(test.runManagerEntry())?"GRID":test.runManagerEntry().executionMode().orElse(settings.execution().defaultExecutionMode());
        String worker=Thread.currentThread().getName(); String session="";
        var steps=new ArrayList<FrameworkExecutionEngine.Step>();
        Path shotDir=artifactDirectory.resolve("screenshots").resolve(safe(testCase)+"-row"+test.runManagerEntry().sourceRowNumber())
                .resolve("data-row-"+data.sourceRowNumber()+"-iteration-"+safe(data.rawIteration())).resolve("attempt-"+attempt);
        WebDriver raw=null;
        try {
            Path download=artifactDirectory.resolve("downloads").resolve(safe(testCase)+"-row"+test.runManagerEntry().sourceRowNumber())
                    .resolve("data-row-"+data.sourceRowNumber()+"-iteration-"+safe(data.rawIteration())).resolve("attempt-"+attempt);
            raw=drivers.create(test.runManagerEntry(),download);
            activeDrivers.put(Thread.currentThread(), raw);
            if(raw instanceof RemoteWebDriver remote && remote.getSessionId()!=null)session=remote.getSessionId().toString();
            try(CraftDriver craftDriver=new CraftDriver(raw,settings.execution().objectSyncTimeout())) {
                KeywordExecutor executor=new KeywordExecutor(craftDriver.get(),settings);
                for(int i=0;i<test.businessFlowKeywords().size();i++) {
                    String keyword=test.businessFlowKeywords().get(i); Instant stepStart=Instant.now();
                    String status="PASS",message="",trace="",screenshot="";
                    try {
                        executor.execute(keyword,Map.copyOf(data.values()));
                        screenshot=capture(craftDriver.get(),testCase,data,keyword,false,shotDir,artifactDirectory);
                    } catch(RuntimeException|AssertionError error) {
                        status="FAIL";message=redact(safeMessage(error),data.values());trace=redactedTrace(error,data.values());
                        screenshot=capture(craftDriver.get(),testCase,data,keyword,true,shotDir,artifactDirectory);
                        log.error("Test case '{}' (Run Manager row {}) keyword '{}' failed: {}",testCase,
                                test.runManagerEntry().sourceRowNumber(),keyword,message);
                    }
                    steps.add(new FrameworkExecutionEngine.Step(executionId,test.runManagerEntry().testScenario(),testCase,
                            keyword,status,stepStart,Instant.now(),attempt,browser,mode,worker,message,trace,screenshot));
                    if(status.equals("FAIL")&&!settings.execution().onError().equalsIgnoreCase("CONTINUE")) {
                        for(int j=i+1;j<test.businessFlowKeywords().size();j++){Instant now=Instant.now();steps.add(new FrameworkExecutionEngine.Step(
                                executionId,test.runManagerEntry().testScenario(),testCase,test.businessFlowKeywords().get(j),"SKIP",
                                now,now,attempt,browser,mode,worker,"Skipped after prior keyword failure under OnError="+settings.execution().onError(),"",""));}
                        break;
                    }
                }
                if (drivers.isGridExecution(test.runManagerEntry()) && raw instanceof HasDownloads downloads) {
                    retrieveRemoteDownloads(downloads, download);
                }
            }
        } catch(Exception|AssertionError error) {
            Instant now=Instant.now(); String key="__driver_or_cleanup__";
            String msg=redact(safeMessage(error),data.values()); String trace=redactedTrace(error,data.values());
            steps.add(new FrameworkExecutionEngine.Step(executionId,test.runManagerEntry().testScenario(),testCase,key,"FAIL",
                    now,now,attempt,browser,mode,worker,msg,trace,""));
            log.error("Test case '{}' at Run Manager Excel row {} could not complete: {}",testCase,
                    test.runManagerEntry().sourceRowNumber(),msg);
        }
        if (raw != null) activeDrivers.remove(Thread.currentThread(), raw);
        boolean passed=steps.stream().noneMatch(s->s.status().equals("FAIL"));
        return new FrameworkExecutionEngine.AttemptResult(attempt,passed,started,Instant.now(),browser,mode,worker,session,List.copyOf(steps));
    }

    private void retrieveRemoteDownloads(HasDownloads downloads, Path directory) throws java.io.IOException {
        Files.createDirectories(directory);
        for (HasDownloads.DownloadedFile remoteFile : downloads.getDownloadedFiles()) {
            String name=remoteFile.getName();
            String baseName=Path.of(name).getFileName().toString();
            if (!name.equals(baseName) || !baseName.equals(safe(baseName)))
                throw new java.io.IOException("Unsafe remote download filename returned by Grid");
            Path destination=directory.resolve(baseName).normalize();
            if (!destination.startsWith(directory.normalize())) throw new java.io.IOException("Unsafe remote download filename returned by Grid");
            downloads.downloadFile(name,directory);
            if (!Files.isRegularFile(destination)) throw new java.io.IOException("Grid download did not produce the expected file");
        }
        downloads.deleteDownloadableFiles();
    }

    @Override public void cancelActive() {
        activeDrivers.forEach((thread, driver) -> {
            try { driver.quit(); }
            catch (RuntimeException e) { log.warn("Failed to close browser session for worker {} during cancellation: {}", thread.getName(), safeMessage(e)); }
        });
        activeDrivers.clear();
    }

    private String capture(WebDriver driver,String testCase,GeneralDataRecord data,String keyword,boolean failed,Path dir,Path root) {
        boolean enabled=failed?settings.reporting().takeScreenshotFailedStep():settings.reporting().takeScreenshotPassedStep();
        if(!enabled||!(driver instanceof TakesScreenshot camera))return "";
        try {Files.createDirectories(dir);Path file=dir.resolve(safe(keyword)+"-"+(failed?"failed":"passed")+"-"+UUID.randomUUID()+".png");
            Files.write(file,camera.getScreenshotAs(OutputType.BYTES));return root.relativize(file).toString().replace('\\','/');}
        catch(Exception e){log.warn("Screenshot capture failed for test '{}' keyword '{}': {}",testCase,keyword,safeMessage(e));return "";}
    }
    private String redactedTrace(Throwable error,Map<String,String> data) {
        StringWriter writer=new StringWriter();error.printStackTrace(new PrintWriter(writer));String trace=writer.toString();
        return redact(trace,data);
    }
    private String redact(String text,Map<String,String> data){String safe=text;
        for(var entry:data.entrySet())if(isSecret(entry.getKey())&&entry.getValue()!=null&&!entry.getValue().isBlank())safe=safe.replace(entry.getValue(),"[REDACTED]");
        var auth=settings.authentication();
        for(var value:List.of(auth.username().orElse(""),auth.password().orElse(""),auth.domain().orElse(""),settings.alm().almUserId().orElse(""),settings.alm().almUserPassword().orElse("")))if(!value.isBlank())safe=safe.replace(value,"[REDACTED]");
        return safe;
    }
    private static boolean isSecret(String key){String k=key.toLowerCase();return k.contains("password")||k.contains("secret")||k.contains("token")||k.contains("username")||k.contains("userid");}
    private static String safe(String s){return s.replaceAll("[^A-Za-z0-9._-]","_");}
    private static String safeMessage(Throwable t){return t.getMessage()==null?t.getClass().getSimpleName():t.getMessage();}
}
