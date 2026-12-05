package craft.data;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CraftDataTableTest {
    @Test
    void scenarioWorkbookResolutionRejectsPathsOutsideDataSheetDirectory(@TempDir Path tempDir) {
        Path dataSheets = tempDir.resolve("DataSheet");
        assertThrows(DataTableException.class,
                () -> CraftDataTable.resolveScenarioWorkbookPath(dataSheets, "../secrets.xlsx"));
        assertThrows(DataTableException.class,
                () -> CraftDataTable.resolveScenarioWorkbookPath(dataSheets, tempDir.resolve("outside.xls").toString()));
    }

    @Test void rejectsInvalidIterationAndAllowsExplicitEmptyDataSheet(@TempDir Path dir)throws Exception{
        Path invalid=dir.resolve("invalid-iteration.xlsx");
        try(Workbook wb=new XSSFWorkbook()){
            Sheet data=wb.createSheet("General_Data");Row header=data.createRow(0);header.createCell(0).setCellValue("TC_ID");header.createCell(1).setCellValue("Iteration");
            Row row=data.createRow(1);row.createCell(0).setCellValue("TC_BAD");row.createCell(1).setCellValue("first");
            try(OutputStream out=Files.newOutputStream(invalid)){wb.write(out);}
        }
        try(CraftDataTable table=new CraftDataTable(invalid)){
            assertThrows(DataTableException.class,()->table.getGeneralDataRecords("TC_BAD"));
        }
        Path empty=dir.resolve("empty.xlsx");
        try(Workbook wb=new XSSFWorkbook()){
            Sheet data=wb.createSheet("General_Data");data.createRow(0).createCell(0).setCellValue("TC_ID");
            try(OutputStream out=Files.newOutputStream(empty)){wb.write(out);}
        }
        try(CraftDataTable table=new CraftDataTable(empty)){
            assertTrue(table.getGeneralDataRecords("TC_NONE").isEmpty());
        }
    }


    private static final Path WORKSPACE_DATASHEET =
            Path.of("DataSheet", "REGNALL.xlsx").toAbsolutePath().normalize();

    @Test void rejectsDuplicateBusinessFlowIdsAndNumericKeywordSuffixes(@TempDir Path dir) throws Exception {
        Path duplicate = dir.resolve("duplicate.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet flow=wb.createSheet("Business_Flow"); Row h=flow.createRow(0);
            h.createCell(0).setCellValue("TC_ID");h.createCell(1).setCellValue("Keyword_1");
            flow.createRow(1).createCell(0).setCellValue("TC_DUP");flow.createRow(2).createCell(0).setCellValue("TC_DUP");
            try(OutputStream out=Files.newOutputStream(duplicate)){wb.write(out);}
        }
        try(CraftDataTable table=new CraftDataTable(duplicate)){
            DataTableException error=assertThrows(DataTableException.class,()->table.getKeywords("TC_DUP"));
            assertTrue(error.getMessage().contains("rows 2, 3"));
        }
        Path suffix=dir.resolve("suffix.xlsx");
        try(Workbook wb=new XSSFWorkbook()){
            Sheet flow=wb.createSheet("Business_Flow");Row h=flow.createRow(0);h.createCell(0).setCellValue("TC_ID");h.createCell(1).setCellValue("Keyword_1");h.createCell(2).setCellValue("Keyword_01");
            try(OutputStream out=Files.newOutputStream(suffix)){wb.write(out);}
        }
        try(CraftDataTable table=new CraftDataTable(suffix)){
            DataTableException error=assertThrows(DataTableException.class,table::getKeywordColumns);
            assertTrue(error.getMessage().contains("Duplicate Keyword_N suffix 1"));
        }
    }

    @Test
    void readsReferenceRegnallWorkbookWithoutModifyingFile() throws IOException {
        byte[] beforeBytes = Files.readAllBytes(WORKSPACE_DATASHEET);

        try (CraftDataTable table = new CraftDataTable(WORKSPACE_DATASHEET)) {
            assertEquals(List.of("General_Data", "Business_Flow", "Log"), table.getSheetNames());
            assertTrue(table.hasSheet("General_Data"));
            assertTrue(table.hasSheet("Business_Flow"));
            assertTrue(table.hasSheet("Log"));
            assertFalse(table.hasSheet("Missing_Sheet"));

            assertEquals(
                    List.of("TC_ID", "Iteration", "SubIteration", "URL", "LabwareURL", "Username", "Password"),
                    table.getHeaders("General_Data"));

            // Preserves exact TC_ID including internal space after 'Regen_'
            GeneralDataRecord tc001 = table.getGeneralDataRecord("TC001_Regen_ EDMCS_Login", 1, 1);
            assertEquals(2, tc001.sourceRowNumber());
            assertEquals("TC001_Regen_ EDMCS_Login", tc001.tcId());
            assertEquals("https://example.invalid", tc001.url().orElseThrow());
            assertTrue(tc001.labwareUrl().isEmpty());

            // Ordered keywords & blank skipping
            assertEquals(
                    List.of("invokeApplicationRegen", "verifyHomePageInfo"),
                    table.getKeywords("TC001_Regen_ EDMCS_Login"));
            assertEquals(
                    List.of(
                            "invokeApplicationRegen",
                            "verifyHomePageInfo",
                            "clickAbout",
                            "getVersion",
                            "closeVersionEDMCS",
                            "signoutClickUser",
                            "clickSignout"),
                    table.getKeywords("TC002_Regen_ EDMCS_Versioncheck"));

            // Log sheet read-only verification
            List<LogRecord> logs = table.getLogRecords("TC001_Regen_ EDMCS_Login");
            assertEquals(2, logs.size());
            assertEquals("invokeApplicationRegen", logs.get(0).keyword());
            assertEquals("Launch browser and navigate to configured application URL", logs.get(0).description());
        }

        byte[] afterBytes = Files.readAllBytes(WORKSPACE_DATASHEET);
        assertArrayEquals(beforeBytes, afterBytes, "Reference workbook bytes must never be altered by CraftDataTable");
    }

    @Test
    void discoversAndSortsDynamicKeywordColumnsBeyondTenEvenWhenShuffled(@TempDir Path tempDir) throws IOException {
        Path workbookPath = tempDir.resolve("DYNAMIC_FLOW.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet flow = wb.createSheet("Business_Flow");
            Row header = flow.createRow(0);
            header.createCell(0).setCellValue("Keyword_12");
            header.createCell(1).setCellValue("TC_ID");
            header.createCell(2).setCellValue("Keyword_2");
            header.createCell(3).setCellValue("Keyword_10");
            header.createCell(4).setCellValue("Keyword_1");
            header.createCell(5).setCellValue("Keyword_3");

            Row row = flow.createRow(1);
            row.createCell(0).setCellValue("stepTwelve");
            row.createCell(1).setCellValue("TC_DYNAMIC_01");
            row.createCell(2).setCellValue("stepTwo");
            row.createCell(3).setCellValue("stepTen");
            row.createCell(4).setCellValue("stepOne");
            row.createCell(5).setCellValue("   "); // blank cell must be skipped

            try (OutputStream out = Files.newOutputStream(workbookPath)) {
                wb.write(out);
            }
        }

        try (CraftDataTable table = new CraftDataTable(workbookPath)) {
            assertEquals(
                    List.of("Keyword_1", "Keyword_2", "Keyword_3", "Keyword_10", "Keyword_12"),
                    table.getKeywordColumns());
            assertEquals(
                    List.of("stepOne", "stepTwo", "stepTen", "stepTwelve"),
                    table.getKeywords("TC_DYNAMIC_01"));
        }
    }

    @Test
    void supportsIterationAndSubIterationCompositeLookupAndLegacyXls(@TempDir Path tempDir) throws IOException {
        Path xlsPath = tempDir.resolve("LEGACY_SCENARIO.xls");
        try (Workbook wb = new HSSFWorkbook()) {
            Sheet general = wb.createSheet("General_Data");
            Row h = general.createRow(0);
            h.createCell(0).setCellValue("Username");
            h.createCell(1).setCellValue("Password");
            h.createCell(2).setCellValue("SubIteration");
            h.createCell(3).setCellValue("Iteration");
            h.createCell(4).setCellValue("TC_ID");
            h.createCell(5).setCellValue("URL");

            writeRow(general, 1, "user_1_1", "secret_1_1", "1", "1", "TC_MULTI", "https://app.local/1-1");
            writeRow(general, 2, "user_1_2", "secret_1_2", "2", "1", "TC_MULTI", "https://app.local/1-2");
            writeRow(general, 3, "user_2_1", "secret_2_1", "1", "2", "TC_MULTI", "https://app.local/2-1");

            Sheet flow = wb.createSheet("Business_Flow");
            Row fh = flow.createRow(0);
            fh.createCell(0).setCellValue("TC_ID");
            fh.createCell(1).setCellValue("Keyword_1");
            Row fr = flow.createRow(1);
            fr.createCell(0).setCellValue("TC_MULTI");
            fr.createCell(1).setCellValue("loginStep");

            try (OutputStream out = Files.newOutputStream(xlsPath)) {
                wb.write(out);
            }
        }

        Path resolvedPath = CraftDataTable.resolveScenarioWorkbookPath(tempDir, "LEGACY_SCENARIO");
        assertEquals(xlsPath.toAbsolutePath().normalize(), resolvedPath);

        try (CraftDataTable table = new CraftDataTable(resolvedPath)) {
            assertEquals(3, table.getGeneralDataRecords("TC_MULTI").size());

            GeneralDataRecord r12 = table.getGeneralDataRecord("TC_MULTI", 1, 2);
            assertEquals("https://app.local/1-2", r12.url().orElseThrow());
            assertEquals("user_1_2", r12.username().orElseThrow());

            GeneralDataRecord r21 = table.getGeneralDataRecord("TC_MULTI", 2, 1);
            assertEquals("https://app.local/2-1", r21.url().orElseThrow());

            // Verify credentials are redacted in GeneralDataRecord.toString()
            String rendered = r12.toString();
            assertFalse(rendered.contains("secret_1_2"));
            assertFalse(rendered.contains("user_1_2"));
            assertTrue(rendered.contains("[REDACTED]"));

            assertTrue(table.findGeneralDataRecord("TC_MULTI", 9, 9).isEmpty());
            assertThrows(DataTableException.class, () -> table.getGeneralDataRecord("TC_MULTI", 9, 9));
        }
    }

    @Test
    void handlesMissingWorkbookWorksheetAndTestCaseExplicitly(@TempDir Path tempDir) throws IOException {
        Path missingWorkbook = tempDir.resolve("DOES_NOT_EXIST.xlsx");
        assertThrows(DataTableException.class, () -> new CraftDataTable(missingWorkbook));

        Path minimal = tempDir.resolve("MINIMAL.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet flow = wb.createSheet("Business_Flow");
            Row h = flow.createRow(0);
            h.createCell(0).setCellValue("TC_ID");
            h.createCell(1).setCellValue("Keyword_1");
            try (OutputStream out = Files.newOutputStream(minimal)) {
                wb.write(out);
            }
        }

        try (CraftDataTable table = new CraftDataTable(minimal)) {
            DataTableException sheetEx = assertThrows(DataTableException.class,
                    () -> table.getHeaders("General_Data"));
            assertTrue(sheetEx.getMessage().contains("General_Data"));

            assertTrue(table.findKeywords("UNKNOWN_TC").isEmpty());
            DataTableException tcEx = assertThrows(DataTableException.class,
                    () -> table.getKeywords("UNKNOWN_TC"));
            assertTrue(tcEx.getMessage().contains("UNKNOWN_TC"));
        }
    }

    @Test
    void enforcesExplicitDataReferenceResolutionBehavior(@TempDir Path tempDir) throws IOException {
        Path wbPath = tempDir.resolve("REF_TEST.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet general = wb.createSheet("General_Data");
            Row h = general.createRow(0);
            h.createCell(0).setCellValue("TC_ID");
            h.createCell(1).setCellValue("Iteration");
            h.createCell(2).setCellValue("SubIteration");
            h.createCell(3).setCellValue("URL");

            Row r = general.createRow(1);
            r.createCell(0).setCellValue("TC_REF");
            r.createCell(1).setCellValue("1");
            r.createCell(2).setCellValue("1");
            r.createCell(3).setCellValue("#CommonEnvUrl");

            try (OutputStream out = Files.newOutputStream(wbPath)) {
                wb.write(out);
            }
        }

        // Default PendingDataReferenceResolver fails explicitly rather than inventing syntax/values
        try (CraftDataTable defaultTable = new CraftDataTable(wbPath)) {
            GeneralDataRecord raw = defaultTable.getGeneralDataRecord("TC_REF", 1, 1);
            assertEquals("#CommonEnvUrl", raw.getValue("URL"));
            assertThrows(UnresolvedDataReferenceException.class,
                    () -> defaultTable.resolveDataReferences(raw));
        }

        // Pluggable resolver resolves tokens cleanly when configured
        Map<String, String> sharedPool = Map.of("#CommonEnvUrl", "https://qa.internal.example");
        DataReferenceResolver mapResolver = (rawValue, ctx) -> {
            if (!rawValue.startsWith(ctx.identifier())) {
                return rawValue;
            }
            String target = sharedPool.get(rawValue);
            if (target == null) {
                throw new UnresolvedDataReferenceException(rawValue, ctx, "Key not in shared pool");
            }
            return target;
        };

        try (CraftDataTable customTable = new CraftDataTable(wbPath, "General_Data", "#", mapResolver)) {
            GeneralDataRecord raw = customTable.getGeneralDataRecord("TC_REF", 1, 1);
            GeneralDataRecord resolved = customTable.resolveDataReferences(raw);
            assertEquals("https://qa.internal.example", resolved.url().orElseThrow());
        }
    }

    private static void writeRow(Sheet sheet, int rowIndex, String... cells) {
        Row r = sheet.createRow(rowIndex);
        for (int i = 0; i < cells.length; i++) {
            r.createCell(i).setCellValue(cells[i]);
        }
    }
}
