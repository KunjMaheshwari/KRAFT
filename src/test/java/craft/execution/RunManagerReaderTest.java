package craft.execution;

import craft.execution.model.RunManagerEntry;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RunManagerReaderTest {

    private static final Path WORKSPACE_RUN_MANAGER =
            Path.of("Run Manager.xlsx").toAbsolutePath().normalize();

    @Test
    void readsReferenceRunManagerWithoutModifyingFile() throws IOException {
        byte[] before = Files.readAllBytes(WORKSPACE_RUN_MANAGER);

        RunManagerReader reader = new RunManagerReader();
        List<RunManagerEntry> all = reader.readAllEntries(WORKSPACE_RUN_MANAGER, "Regen");
        List<RunManagerEntry> selected = reader.readSelectedEntries(WORKSPACE_RUN_MANAGER, "Regen");

        assertEquals(2, all.size());
        assertTrue(selected.isEmpty(), "Default reference Run Manager rows have Execute=No");

        RunManagerEntry first = all.get(0);
        assertEquals(2, first.sourceRowNumber());
        assertEquals("REGNALL", first.testScenario());
        assertEquals("TC001_Regen_ EDMCS_Login", first.testCase());
        assertEquals(Optional.of("1"), first.testInstance());
        assertFalse(first.isSelected());
        assertEquals("No", first.rawExecute());
        assertEquals(Optional.of("RUN_ALL_ITERATIONS"), first.iterationMode());
        assertEquals(Optional.of(1), first.endIteration());
        assertEquals(Optional.of("LOCAL"), first.executionMode());
        assertTrue(first.mobileToolName().isEmpty());
        assertEquals(Optional.of("CHROME"), first.browser());
        assertTrue(first.browserVersion().isEmpty());
        assertEquals(Optional.of("WINDOWS"), first.platform());
        assertTrue(first.seeTestPort().isEmpty());
        assertEquals(Optional.of("Automation Team"), first.author());
        assertTrue(first.reviewer().isEmpty());
        assertEquals(Optional.of(false), first.rerunStatus());
        assertTrue(first.executionloop().isEmpty());
        assertEquals(Optional.of(0), first.iterationcheck());

        assertEquals(3, all.get(1).sourceRowNumber());
        assertEquals("TC002_Regen_ EDMCS_Versioncheck", all.get(1).testCase());

        byte[] after = Files.readAllBytes(WORKSPACE_RUN_MANAGER);
        assertArrayEquals(before, after, "Reference Run Manager.xlsx bytes must remain unchanged");
    }

    @Test
    void selectsExecuteYesExcludesNoAndPreservesSourceExcelRowNumbers(@TempDir Path tempDir) throws IOException {
        Path rmPath = tempDir.resolve("Run Manager.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            wb.createSheet("OtherSuite");
            Sheet regen = wb.createSheet("Regen");
            // Intentionally shuffle column order to verify dynamic header resolution
            Row h = regen.createRow(0);
            h.createCell(0).setCellValue("Execute");
            h.createCell(1).setCellValue("TestCase");
            h.createCell(2).setCellValue("TestScenario");
            h.createCell(3).setCellValue("Browser");

            // POI index 1 -> Excel row 2 (Selected)
            Row r2 = regen.createRow(1);
            r2.createCell(0).setCellValue("Yes");
            r2.createCell(1).setCellValue("TC001_Regen_ EDMCS_Login");
            r2.createCell(2).setCellValue("REGNALL");
            r2.createCell(3).setCellValue("CHROME");

            // POI index 2 -> Excel row 3 (Excluded)
            Row r3 = regen.createRow(2);
            r3.createCell(0).setCellValue("No");
            r3.createCell(1).setCellValue("TC002_Skipped");
            r3.createCell(2).setCellValue("REGNALL");

            // POI index 3 -> Excel row 4 left completely blank!

            // POI index 4 -> Excel row 5 (Selected, case-insensitive 'YES')
            Row r5 = regen.createRow(4);
            r5.createCell(0).setCellValue("YES");
            r5.createCell(1).setCellValue("TC003_Selected");
            r5.createCell(2).setCellValue("REGNALL");

            try (OutputStream out = Files.newOutputStream(rmPath)) {
                wb.write(out);
            }
        }

        RunManagerReader reader = new RunManagerReader();
        List<RunManagerEntry> all = reader.readAllEntries(rmPath, "Regen");
        assertEquals(3, all.size());
        assertEquals(2, all.get(0).sourceRowNumber());
        assertEquals(3, all.get(1).sourceRowNumber());
        assertEquals(5, all.get(2).sourceRowNumber());

        List<RunManagerEntry> selected = reader.readSelectedEntries(rmPath, "Regen");
        assertEquals(2, selected.size());
        assertEquals("TC001_Regen_ EDMCS_Login", selected.get(0).testCase());
        assertEquals(2, selected.get(0).sourceRowNumber());
        assertEquals("TC003_Selected", selected.get(1).testCase());
        assertEquals(5, selected.get(1).sourceRowNumber());
        // Blank Browser cell on row 5 remains Optional.empty(), not a fabricated default
        assertTrue(selected.get(1).browser().isEmpty());
    }

    @Test
    void rejectsInvalidExecuteValueWithExcelRowNumber(@TempDir Path tempDir) throws IOException {
        Path rmPath = tempDir.resolve("InvalidExecute.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Regen");
            Row h = sheet.createRow(0);
            h.createCell(0).setCellValue("TestScenario");
            h.createCell(1).setCellValue("TestCase");
            h.createCell(2).setCellValue("Execute");

            Row r2 = sheet.createRow(1);
            r2.createCell(0).setCellValue("REGNALL");
            r2.createCell(1).setCellValue("TC_BAD_EXEC");
            r2.createCell(2).setCellValue("True"); // Must be Yes or No

            try (OutputStream out = Files.newOutputStream(rmPath)) {
                wb.write(out);
            }
        }

        RunManagerReader reader = new RunManagerReader();
        RunManagerException ex = assertThrows(RunManagerException.class,
                () -> reader.readAllEntries(rmPath, "Regen"));
        assertTrue(ex.getMessage().contains("Excel row 2"));
        assertTrue(ex.getMessage().contains("Expected 'Yes' or 'No'"));
    }

    @Test void rejectsDuplicateHeadersAndCorruptWorkbooks(@TempDir Path tempDir)throws IOException{
        Path duplicate=tempDir.resolve("duplicate-header.xlsx");
        try(Workbook wb=new XSSFWorkbook()){
            Sheet sheet=wb.createSheet("Regen");Row h=sheet.createRow(0);
            h.createCell(0).setCellValue("TestScenario");h.createCell(1).setCellValue("TestCase");
            h.createCell(2).setCellValue("Execute");h.createCell(3).setCellValue("Execute");
            try(OutputStream out=Files.newOutputStream(duplicate)){wb.write(out);}
        }
        assertThrows(RunManagerException.class,()->new RunManagerReader().readAllEntries(duplicate,"Regen"));
        Path corrupt=tempDir.resolve("corrupt.xlsx");Files.writeString(corrupt,"not an OOXML workbook");
        assertThrows(RunManagerException.class,()->new RunManagerReader().readAllEntries(corrupt,"Regen"));
    }

    @Test
    void rejectsMissingMandatoryFieldsAndMissingWorksheet(@TempDir Path tempDir) throws IOException {
        Path rmPath = tempDir.resolve("MissingField.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Regen");
            Row h = sheet.createRow(0);
            h.createCell(0).setCellValue("TestScenario");
            h.createCell(1).setCellValue("TestCase");
            h.createCell(2).setCellValue("Execute");

            Row r2 = sheet.createRow(1);
            r2.createCell(0).setCellValue("REGNALL");
            r2.createCell(1).setCellValue(""); // Missing TestCase
            r2.createCell(2).setCellValue("Yes");

            try (OutputStream out = Files.newOutputStream(rmPath)) {
                wb.write(out);
            }
        }

        RunManagerReader reader = new RunManagerReader();
        RunManagerException missingFieldEx = assertThrows(RunManagerException.class,
                () -> reader.readAllEntries(rmPath, "Regen"));
        assertTrue(missingFieldEx.getMessage().contains("TestCase"));
        assertTrue(missingFieldEx.getMessage().contains("Excel row 2"));

        RunManagerException missingSheetEx = assertThrows(RunManagerException.class,
                () -> reader.readAllEntries(rmPath, "NonExistentTab"));
        assertTrue(missingSheetEx.getMessage().contains("NonExistentTab"));
    }
}
