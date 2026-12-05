package craft.execution;

import craft.config.Settings;
import craft.Allocator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises Excel selection, data resolution, keyword dispatch, page objects and a real local browser. */
class DemoEndToEndTest {
    @Test
    void threeExcelDrivenDemoScenariosPassThroughTheFramework(@TempDir Path root) throws Exception {
        Files.copy(Path.of("Global Settings.properties"), root.resolve("Global Settings.properties"));
        Path props = root.resolve("Global Settings.properties");
        String config = Files.readString(props)
                .replace("RunConfiguration=Regen", "RunConfiguration=Demo")
                .replace("Headless=False", "Headless=True")
                .replace("TakeScreenshotFailedStep=True", "TakeScreenshotFailedStep=False")
                .replace("TakeScreenshotPassedStep=True", "TakeScreenshotPassedStep=True")
                .replace("HtmlReport=True", "HtmlReport=True")
                + "\nParallelExecution=True\nNumberOfThreads=3\nExcelReport=True\n";
        Files.writeString(props, config);
        writeRunManager(root.resolve("Run Manager.xlsx"));
        Path dataDir = Files.createDirectories(root.resolve("DataSheet"));
        writeDataSheet(dataDir.resolve("DEMO.xlsx"));

        Settings settings = Settings.loadAndValidateFromRoot(root);
        var resolved = new RunManagerExecutor(root, settings).resolveSelectedTestCases();
        assertEquals(3, resolved.size());
        var summary = Allocator.run(root);
        assertEquals(3, summary.scenarios());
        assertEquals(3, summary.passed());
        assertEquals(0, summary.failed());
        assertEquals(3,summary.iterationResults().stream().map(i->i.attempts().get(0).worker()).distinct().count());
        assertEquals(3,summary.iterationResults().stream().map(i->i.attempts().get(0).sessionId()).distinct().count());
        try(var reports=Files.list(root.resolve("test-output"))){
            Path reportDir=reports.filter(Files::isDirectory).findFirst().orElseThrow();
            assertTrue(Files.isRegularFile(reportDir.resolve("craft-report.html")));
            assertTrue(Files.isRegularFile(reportDir.resolve("craft-report.xlsx")));
            String report=Files.readString(reportDir.resolve("craft-report.html"));assertTrue(report.contains("href='screenshots/"));
            try(var artifacts=Files.walk(reportDir)){assertTrue(artifacts.anyMatch(p->p.toString().endsWith(".png")));}
        }
    }

    private static void writeRunManager(Path path) throws Exception {
        try (var wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Demo");
            String[] headers = {"TestScenario", "TestCase", "Execute", "IterationMode", "EndIteration", "ExecutionMode", "Browser"};
            Row h = sheet.createRow(0); for (int i=0;i<headers.length;i++) h.createCell(i).setCellValue(headers[i]);
            String[][] cases = {
                    {"DEMO", "DEMO_LOGIN_OK", "Yes", "RUN_ALL_ITERATIONS", "1", "LOCAL", "Chrome"},
                    {"DEMO", "DEMO_LOGIN_BAD", "Yes", "RUN_ALL_ITERATIONS", "1", "LOCAL", "Chrome"},
                    {"DEMO", "DEMO_MULTI", "Yes", "RUN_ALL_ITERATIONS", "1", "LOCAL", "Chrome"}};
            for (int r=0;r<cases.length;r++) { Row row=sheet.createRow(r+1);for(int c=0;c<cases[r].length;c++)row.createCell(c).setCellValue(cases[r][c]); }
            try(OutputStream out=Files.newOutputStream(path)){wb.write(out);}
        }
    }
    private static void writeDataSheet(Path path) throws Exception {
        String html = DemoEndToEndTest.class.getResource("/demo/demo-app.html").toURI().toString();
        try(var wb=new XSSFWorkbook()) {
            Sheet general=wb.createSheet("General_Data");
            String[] gh={"TC_ID","Iteration","SubIteration","URL","Username","Password","ExpectedMessage","ExpectedVersion"};
            Row h=general.createRow(0);for(int i=0;i<gh.length;i++)h.createCell(i).setCellValue(gh[i]);
            String[][] rows={
                    {"DEMO_LOGIN_OK","1","1",html,"demo","craft","Welcome","CRAFT Demo 1.0"},
                    {"DEMO_LOGIN_BAD","1","1",html,"bad","wrong","Invalid credentials","CRAFT Demo 1.0"},
                    {"DEMO_MULTI","1","1",html,"demo","craft","Form ready","CRAFT Demo 1.0"}};
            for(int r=0;r<rows.length;r++){Row row=general.createRow(r+1);for(int c=0;c<rows[r].length;c++)row.createCell(c).setCellValue(rows[r][c]);}
            Sheet flow=wb.createSheet("Business_Flow");Row fh=flow.createRow(0);fh.createCell(0).setCellValue("TC_ID");
            List<String[]> steps=List.of(
                    new String[]{"demoOpenApplication","demoLogin","demoVerifyLoginSuccess","demoLogout"},
                    new String[]{"demoOpenApplication","demoLogin","demoVerifyLoginFailure"},
                    new String[]{"demoOpenApplication","demoVerifyHome","demoNavigateAbout","demoVerifyVersion","demoCloseAbout","demoSubmitForm","demoVerifyForm"});
            int max=steps.stream().mapToInt(a->a.length).max().orElse(0);
            for(int i=1;i<=max;i++)fh.createCell(i).setCellValue("Keyword_"+i);
            for(int r=0;r<rows.length;r++){Row row=flow.createRow(r+1);row.createCell(0).setCellValue(rows[r][0]);for(int c=0;c<steps.get(r).length;c++)row.createCell(c+1).setCellValue(steps.get(r)[c]);}
            Sheet log=wb.createSheet("Log");Row lh=log.createRow(0);
            lh.createCell(0).setCellValue("TestCase_Name");lh.createCell(1).setCellValue("Keyword");lh.createCell(2).setCellValue("Description");
            try(OutputStream out=Files.newOutputStream(path)){wb.write(out);}
        }
    }
}
