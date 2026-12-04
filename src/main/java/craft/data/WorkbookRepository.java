package craft.data;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class WorkbookRepository {
    private final Path root;
    public WorkbookRepository(Path root) { this.root = root; }

    public List<Map<String,String>> readSheet(Path workbookPath, String sheetName) throws IOException {
        if (!Files.exists(workbookPath)) throw new FileNotFoundException("Workbook not found: " + workbookPath);
        try (InputStream in = Files.newInputStream(workbookPath); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheet(sheetName);
            if (sheet == null) throw new IllegalArgumentException("Sheet '" + sheetName + "' not found in " + workbookPath);
            DataFormatter formatter = new DataFormatter();
            Row header = sheet.getRow(0);
            if (header == null) return List.of();
            List<String> headers = new ArrayList<>();
            for (Cell c : header) headers.add(formatter.formatCellValue(c).trim());
            List<Map<String,String>> rows = new ArrayList<>();
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r); if (row == null) continue;
                Map<String,String> data = new LinkedHashMap<>();
                boolean blank = true;
                for (int c = 0; c < headers.size(); c++) {
                    String value = row.getCell(c) == null ? "" : formatter.formatCellValue(row.getCell(c)).trim();
                    if (!value.isEmpty()) blank = false;
                    data.put(headers.get(c), value);
                }
                if (!blank) rows.add(data);
            }
            return rows;
        }
    }
    public Path runManager() { return root.resolve("Run Manager.xlsx"); }
    public Path dataSheet() { return root.resolve("DataSheet").resolve("REGNALL.xlsx"); }
}
