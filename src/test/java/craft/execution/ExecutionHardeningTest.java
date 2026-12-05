package craft.execution;

import craft.config.Settings;
import craft.data.GeneralDataRecord;
import craft.execution.model.ResolvedTestCaseData;
import craft.execution.model.RunManagerEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ExecutionHardeningTest {
    @Test void emptyIterationSelectionFailsWithoutLeavingAnEmptyRunDirectory(@TempDir Path root)throws Exception{
        Settings settings=settings(root,"");var base=test("EMPTY_CASE",1);
        var input=new ResolvedTestCaseData(base.runManagerEntry(),base.dataSheetPath(),List.of(),List.of("pass"),List.of());
        Path reports=root.resolve(settings.reporting().testNgReportPath());
        assertThrows(RunManagerException.class,()->new FrameworkExecutionEngine(root,settings,
                (t,d,a,id,dir)->{fail("attempt runner must not execute without data rows");return null;}).execute(List.of(input)));
        assertFalse(Files.exists(reports));
    }

    @Test void unexpectedAttemptFailuresRedactSensitiveTestDataFromReports(@TempDir Path root)throws Exception{
        String secret="fixture-password-should-not-escape";
        Settings settings=settings(root,"ExcelReport=True\nRetryAttempts=0\n");
        var base=test("REDACTION_CASE",1);
        var record=new GeneralDataRecord(2,"REDACTION_CASE","1",OptionalInt.of(1),"1",OptionalInt.of(1),
                Map.of("Password",secret,"URL","file:///demo.html"));
        var input=new ResolvedTestCaseData(base.runManagerEntry(),base.dataSheetPath(),List.of(record),List.of("fails"),List.of());
        AttemptRunner runner=(t,d,a,id,dir)->{throw new IllegalStateException("unexpected connector failure involving "+d.values().get("Password"));};

        var summary=new FrameworkExecutionEngine(root,settings,runner).execute(List.of(input));
        assertEquals(1,summary.failed());
        String html=Files.readString(summary.reportDirectory().resolve("craft-report.html"));
        assertFalse(html.contains(secret));assertTrue(html.contains("[REDACTED]"));
        try(var wb=org.apache.poi.ss.usermodel.WorkbookFactory.create(summary.reportDirectory().resolve("craft-report.xlsx").toFile())){
            var formatter=new org.apache.poi.ss.usermodel.DataFormatter();
            for(var sheet:wb)for(var row:sheet)for(var cell:row)
                assertFalse(formatter.formatCellValue(cell).contains(secret),"secret appeared in report workbook");
        }
    }

    @Test void reportsKeepRunManagerInstanceAndDataSubIterationScopedToTheirRow(@TempDir Path root)throws Exception{
        Settings settings=settings(root,"ExcelReport=True\n");
        var base=test("AUDIT_CASE",7);
        var entry=RunManagerEntry.builder().sourceRowNumber(8).testScenario("DEMO").testCase("AUDIT_CASE")
                .testInstance("opaque-instance-42").execute(true,"Yes").build();
        var record=new GeneralDataRecord(9,"AUDIT_CASE","3",OptionalInt.of(3),"5",OptionalInt.of(5),Map.of("URL","file:///demo.html"));
        var selected=new ResolvedTestCaseData(entry,base.dataSheetPath(),List.of(record),List.of("pass"),List.of());
        AttemptRunner runner=(t,d,a,id,dir)->{Instant now=Instant.now();var step=new FrameworkExecutionEngine.Step(id,"DEMO","AUDIT_CASE","pass","PASS",now,now,a,"fake","LOCAL",Thread.currentThread().getName(),"","","");return new FrameworkExecutionEngine.AttemptResult(a,true,now,now,"fake","LOCAL",Thread.currentThread().getName(),"session",List.of(step));};
        var summary=new FrameworkExecutionEngine(root,settings,runner).execute(List.of(selected));
        String html=Files.readString(summary.reportDirectory().resolve("craft-report.html"));
        assertTrue(html.contains("opaque-instance-42"));assertTrue(html.contains("<td>5</td>"));
        assertTrue(Files.isRegularFile(summary.reportDirectory().resolve("execution-metadata.properties")));
        assertTrue(Files.readString(summary.reportDirectory().resolve("execution.log")).contains("row=8"));
        try(var wb=org.apache.poi.ss.usermodel.WorkbookFactory.create(summary.reportDirectory().resolve("craft-report.xlsx").toFile())){
            var scenarios=wb.getSheet("Scenarios");assertEquals("TestInstance",scenarios.getRow(0).getCell(3).getStringCellValue());
            assertEquals("opaque-instance-42",scenarios.getRow(1).getCell(3).getStringCellValue());
            assertEquals("5",scenarios.getRow(1).getCell(5).getStringCellValue());
            var keywords=wb.getSheet("Keywords");assertEquals("RunManagerRow",keywords.getRow(0).getCell(1).getStringCellValue());
            assertEquals("8",keywords.getRow(1).getCell(1).getStringCellValue());
        }
    }

    @Test void parallelIterationsUseIndependentWorkersAndUniqueReportArtifacts(@TempDir Path root)throws Exception{
        Settings settings=settings(root,"ParallelExecution=True\nNumberOfThreads=3\nRetryAttempts=0\nExcelReport=True\n");
        AtomicInteger active=new AtomicInteger(),max=new AtomicInteger();CountDownLatch barrier=new CountDownLatch(3);
        AttemptRunner runner=(test,data,attempt,id,dir)->{
            int current=active.incrementAndGet();max.accumulateAndGet(current,Math::max);barrier.countDown();
            try{assertTrue(barrier.await(10,TimeUnit.SECONDS),"parallel workers did not reach the barrier");}
            catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);}
            finally{active.decrementAndGet();}
            Instant now=Instant.now();String worker=Thread.currentThread().getName();String session=UUID.randomUUID().toString();
            var step=new FrameworkExecutionEngine.Step(id,"DEMO",test.runManagerEntry().testCase(),"pass","PASS",now,now,attempt,"fake","LOCAL",worker,"","","");
            return new FrameworkExecutionEngine.AttemptResult(attempt,true,now,now,"fake","LOCAL",worker,session,List.of(step));
        };
        var summary=new FrameworkExecutionEngine(root,settings,runner).execute(List.of(test("TC_A",1),test("TC_B",2),test("TC_C",3)));
        assertEquals(3,max.get());assertEquals(3,summary.passed());assertEquals(0,summary.failed());
        assertEquals(3,summary.iterationResults().stream().map(i->i.attempts().get(0).worker()).distinct().count());
        assertEquals(3,summary.iterationResults().stream().map(i->i.attempts().get(0).sessionId()).distinct().count());
        assertTrue(Files.isRegularFile(summary.reportDirectory().resolve("craft-report.html")));
        try(var wb=org.apache.poi.ss.usermodel.WorkbookFactory.create(summary.reportDirectory().resolve("craft-report.xlsx").toFile())){
            assertEquals(List.of("Summary","Scenarios","Keywords","Failures"),java.util.stream.IntStream.range(0,wb.getNumberOfSheets()).mapToObj(wb::getSheetName).toList());
        }
        assertTrue(Thread.getAllStackTraces().keySet().stream().noneMatch(t->t.isAlive()&&t.getName().startsWith("craft-worker-")),"worker pool should be shut down");
        var next=new FrameworkExecutionEngine(root,settings,runner).execute(List.of(test("TC_A",1)));
        assertNotEquals(summary.executionId(),next.executionId());assertNotEquals(summary.reportDirectory(),next.reportDirectory());
    }

    @Test void interruptionCancelsParallelWorkersAndRequestsActiveResourceCleanup(@TempDir Path root)throws Exception{
        Settings settings=settings(root,"ParallelExecution=True\nNumberOfThreads=2\nRetryAttempts=0\n");
        CountDownLatch enteredRunner=new CountDownLatch(1);AtomicInteger cancellations=new AtomicInteger();AtomicReference<Throwable> result=new AtomicReference<>();
        AttemptRunner runner=new AttemptRunner(){
            @Override public FrameworkExecutionEngine.AttemptResult run(ResolvedTestCaseData test,GeneralDataRecord data,int attempt,String id,Path dir){
                enteredRunner.countDown();
                try{new CountDownLatch(1).await();throw new AssertionError("worker should be interrupted");}
                catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException("worker interrupted",e);}
            }
            @Override public void cancelActive(){cancellations.incrementAndGet();}
        };
        Thread caller=new Thread(()->{try{new FrameworkExecutionEngine(root,settings,runner).execute(List.of(test("INTERRUPT",1)));}
            catch(Throwable e){result.set(e);}},"craft-interruption-test");
        caller.start();assertTrue(enteredRunner.await(5,TimeUnit.SECONDS));caller.interrupt();caller.join(5000);
        assertFalse(caller.isAlive(),"execution caller must terminate after interruption");
        assertInstanceOf(IllegalStateException.class,result.get());assertTrue(cancellations.get()>0);
    }

    @Test void retriesAreBoundedAndRetainEveryAttempt(@TempDir Path root)throws Exception{
        Settings settings=settings(root,"ParallelExecution=False\nNumberOfThreads=4\nRetryAttempts=2\nExcelReport=True\n");
        AtomicIntegerArray attempts=new AtomicIntegerArray(2);
        AttemptRunner runner=(test,data,attempt,id,dir)->{
            int index=test.runManagerEntry().testCase().equals("FLAKY")?0:1;attempts.incrementAndGet(index);
            boolean pass=index==0&&attempt>=2;Instant now=Instant.now();String status=pass?"PASS":"FAIL";
            String trace=pass?"":"java.lang.AssertionError: expected fail\n at demo.step(Demo.java:12)";
            String screenshot="";
            if(!pass){try{Path image=dir.resolve("screenshots/failure.png");Files.createDirectories(image.getParent());Files.write(image,new byte[]{1,2,3});screenshot="screenshots/failure.png";}catch(Exception e){throw new RuntimeException(e);}}
            var step=new FrameworkExecutionEngine.Step(id,"DEMO",test.runManagerEntry().testCase(),"check",status,now,now,attempt,"fake","LOCAL",Thread.currentThread().getName(),pass?"":"expected fail",trace,screenshot);
            return new FrameworkExecutionEngine.AttemptResult(attempt,pass,now,now,"fake","LOCAL",Thread.currentThread().getName(),"session-"+attempt,List.of(step));
        };
        var summary=new FrameworkExecutionEngine(root,settings,runner).execute(List.of(test("FLAKY",1),test("ALWAYS_FAIL",2)));
        assertEquals(1,summary.passed());assertEquals(1,summary.failed());
        assertEquals(2,attempts.get(0));assertEquals(3,attempts.get(1));
        assertEquals(2,summary.iterationResults().get(0).attempts().size());
        assertEquals(3,summary.iterationResults().get(1).attempts().size());
        assertEquals("FAIL",summary.iterationResults().get(1).status());
        String html=Files.readString(summary.reportDirectory().resolve("craft-report.html"));
        assertTrue(html.contains("attempt=3")||html.contains(">3</td>"));assertTrue(html.contains("expected fail"));
        assertTrue(html.contains("java.lang.AssertionError"));assertTrue(html.contains("href='screenshots/failure.png'"));
        assertTrue(Files.isRegularFile(summary.reportDirectory().resolve("craft-report.xlsx")));
    }

    @Test void enabledDataSheetLoggingWritesAnIsolatedWorkbookCopy(@TempDir Path root)throws Exception{
        Settings settings=settings(root,"WriteDataSheetLog=True\n");Path workbook=root.resolve("fixture.xlsx");
        try(var wb=new org.apache.poi.xssf.usermodel.XSSFWorkbook()){
            var log=wb.createSheet("Log");var h=log.createRow(0);h.createCell(0).setCellValue("TestCase_Name");h.createCell(1).setCellValue("Keyword");h.createCell(2).setCellValue("Description");
            try(var out=Files.newOutputStream(workbook)){wb.write(out);}
        }
        byte[] before=Files.readAllBytes(workbook);var base=test("LOG_CASE",1);
        var input=new ResolvedTestCaseData(base.runManagerEntry(),workbook,base.generalDataRecords(),base.businessFlowKeywords(),base.logRecords());
        AttemptRunner runner=(t,d,a,id,dir)->{Instant now=Instant.now();var step=new FrameworkExecutionEngine.Step(id,"DEMO","LOG_CASE","pass","PASS",now,now,a,"fake","LOCAL",Thread.currentThread().getName(),"","","");return new FrameworkExecutionEngine.AttemptResult(a,true,now,now,"fake","LOCAL",Thread.currentThread().getName(),"s1",List.of(step));};
        var summary=new FrameworkExecutionEngine(root,settings,runner).execute(List.of(input));
        String copy=summary.iterationResults().get(0).logCopy();assertFalse(copy.isBlank());
        try(var wb=org.apache.poi.ss.usermodel.WorkbookFactory.create(summary.reportDirectory().resolve(copy).toFile())){
            var row=wb.getSheet("Log").getRow(1);assertEquals("LOG_CASE",row.getCell(0).getStringCellValue());assertEquals("pass",row.getCell(1).getStringCellValue());assertTrue(row.getCell(2).getStringCellValue().contains("status=PASS"));
        }
        assertArrayEquals(before,Files.readAllBytes(workbook));
    }

    private static ResolvedTestCaseData test(String id,int row){
        var entry=RunManagerEntry.builder().sourceRowNumber(row+1).testScenario("DEMO").testCase(id).execute(true,"Yes")
                .iterationMode("RUN_ALL_ITERATIONS").endIteration(java.util.Optional.empty()).build();
        var record=new GeneralDataRecord(row+1,id,"1",OptionalInt.of(1),"1",OptionalInt.of(1),Map.of("URL","file:///demo.html"));
        return new ResolvedTestCaseData(entry,Path.of("fixture.xlsx").toAbsolutePath(),List.of(record),List.of("pass"),List.of());
    }
    private static Settings settings(Path root,String overrides)throws Exception{
        Files.createDirectories(root);Files.copy(Path.of("Global Settings.properties"),root.resolve("Global Settings.properties"));
        Files.writeString(root.resolve("Global Settings.properties"),Files.readString(root.resolve("Global Settings.properties"))+"\n"+overrides);
        return Settings.loadAndValidateFromRoot(root);
    }
}
