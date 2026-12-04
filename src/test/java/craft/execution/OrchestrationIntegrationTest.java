package craft.execution;

import craft.config.Settings;
import craft.data.DataTableException;
import craft.execution.model.ResolvedTestCaseData;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrchestrationIntegrationTest {

    private static final Path WORKSPACE_ROOT = Path.of(".").toAbsolutePath().normalize();

    @Test
    void executesCleanlyAgainstDefaultWorkspaceWhenAllRowsAreExecuteNo() {
        Settings settings = Settings.loadAndValidateFromRoot(WORKSPACE_ROOT);
        RunManagerExecutor executor = new RunManagerExecutor(WORKSPACE_ROOT, settings);

        List<ResolvedTestCaseData> resolved = executor.execute();
        assertTrue(resolved.isEmpty());
    }

    @Test
    void connectsSettingsRunManagerAndCraftDataTableEndToEnd(@TempDir Path tempProjectRoot) throws IOException {
        // Copy reference files into isolated @TempDir so reference workbooks remain untouched
        Files.copy(WORKSPACE_ROOT.resolve("Global Settings.properties"),
                tempProjectRoot.resolve("Global Settings.properties"));
        Path tempDataSheetDir = Files.createDirectories(tempProjectRoot.resolve("DataSheet"));
        Files.copy(WORKSPACE_ROOT.resolve("DataSheet").resolve("REGNALL.xlsx"),
                tempDataSheetDir.resolve("REGNALL.xlsx"));

        // Enable Execute=Yes on both rows inside the temporary Run Manager copy
        Path tempRunManager = tempProjectRoot.resolve("Run Manager.xlsx");
        try (InputStream in = Files.newInputStream(WORKSPACE_ROOT.resolve("Run Manager.xlsx"));
             Workbook wb = WorkbookFactory.create(in)) {
            Sheet regen = wb.getSheet("Regen");
            Row header = regen.getRow(0);
            int executeCol = -1;
            for (int c = 0; c < header.getLastCellNum(); c++) {
                if ("Execute".equals(header.getCell(c).getStringCellValue())) {
                    executeCol = c;
                    break;
                }
            }
            assertTrue(executeCol >= 0);
            // Replace inlineStr cell cleanly when rewriting temporary test workbook
            regen.getRow(1).removeCell(regen.getRow(1).getCell(executeCol));
            regen.getRow(1).createCell(executeCol).setCellValue("Yes");
            regen.getRow(2).removeCell(regen.getRow(2).getCell(executeCol));
            regen.getRow(2).createCell(executeCol).setCellValue("Yes");

            try (OutputStream out = Files.newOutputStream(tempRunManager)) {
                wb.write(out);
            }
        }

        Settings settings = Settings.loadAndValidateFromRoot(tempProjectRoot);
        RunManagerExecutor executor = new RunManagerExecutor(tempProjectRoot, settings);
        List<ResolvedTestCaseData> resolved = executor.execute();

        assertEquals(2, resolved.size());

        ResolvedTestCaseData first = resolved.get(0);
        assertEquals("TC001_Regen_ EDMCS_Login", first.runManagerEntry().testCase());
        assertEquals(2, first.runManagerEntry().sourceRowNumber());
        assertEquals(1, first.generalDataRecords().size());
        assertEquals("https://example.invalid", first.generalDataRecords().get(0).url().orElseThrow());
        assertEquals(List.of("invokeApplicationRegen", "verifyHomePageInfo"), first.businessFlowKeywords());
        assertEquals(2, first.logRecords().size());

        ResolvedTestCaseData second = resolved.get(1);
        assertEquals("TC002_Regen_ EDMCS_Versioncheck", second.runManagerEntry().testCase());
        assertEquals(3, second.runManagerEntry().sourceRowNumber());
        assertEquals(1, second.generalDataRecords().size());
        assertEquals(
                List.of(
                        "invokeApplicationRegen",
                        "verifyHomePageInfo",
                        "clickAbout",
                        "getVersion",
                        "closeVersionEDMCS",
                        "signoutClickUser",
                        "clickSignout"),
                second.businessFlowKeywords());
        assertTrue(second.logRecords().isEmpty());
    }

    @Test
    void failsActionablyWhenSelectedTestCaseMissingFromBusinessFlow(@TempDir Path tempProjectRoot) throws IOException {
        Files.copy(WORKSPACE_ROOT.resolve("Global Settings.properties"),
                tempProjectRoot.resolve("Global Settings.properties"));
        Path tempDataSheetDir = Files.createDirectories(tempProjectRoot.resolve("DataSheet"));
        Files.copy(WORKSPACE_ROOT.resolve("DataSheet").resolve("REGNALL.xlsx"),
                tempDataSheetDir.resolve("REGNALL.xlsx"));

        Path tempRunManager = tempProjectRoot.resolve("Run Manager.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet regen = wb.createSheet("Regen");
            Row h = regen.createRow(0);
            h.createCell(0).setCellValue("TestScenario");
            h.createCell(1).setCellValue("TestCase");
            h.createCell(2).setCellValue("Execute");

            Row r2 = regen.createRow(1);
            r2.createCell(0).setCellValue("REGNALL");
            r2.createCell(1).setCellValue("TC999_NonExistent");
            r2.createCell(2).setCellValue("Yes");

            try (OutputStream out = Files.newOutputStream(tempRunManager)) {
                wb.write(out);
            }
        }

        Settings settings = Settings.loadAndValidateFromRoot(tempProjectRoot);
        RunManagerExecutor executor = new RunManagerExecutor(tempProjectRoot, settings);
        DataTableException ex = assertThrows(DataTableException.class, executor::execute);
        assertTrue(ex.getMessage().contains("TC999_NonExistent"));
    }
}
