package craft.data;

import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class DataSheetLogWriterTest {
    @Test void failedWriteLeavesNeitherPartialWorkbookNorStagingFile(@TempDir Path dir)throws Exception{
        Path source=dir.resolve("invalid.xlsx");
        try(var wb=new XSSFWorkbook()){
            wb.createSheet("General_Data");
            try(var out=Files.newOutputStream(source)){wb.write(out);}
        }
        Path destination=dir.resolve("run/copy.xlsx");
        assertThrows(DataTableException.class,()->new DataSheetLogWriter().writeCopy(source,destination,List.of()));
        assertFalse(Files.exists(destination));
        try(var files=Files.list(destination.getParent())){
            assertTrue(files.noneMatch(p->p.getFileName().toString().startsWith(".craft-datasheet-log-")));
        }
    }

    @Test void concurrentWritersPersistToIndependentCopiesAndKeepReferenceWorkbookIntact(@TempDir Path dir)throws Exception{
        Path source=dir.resolve("REGNALL.xlsx");
        try(var wb=new XSSFWorkbook()){
            var log=wb.createSheet("Log");var h=log.createRow(0);h.createCell(0).setCellValue("TestCase_Name");h.createCell(1).setCellValue("Keyword");h.createCell(2).setCellValue("Description");
            try(var out=Files.newOutputStream(source)){wb.write(out);}
        }
        byte[] before=Files.readAllBytes(source);var writer=new DataSheetLogWriter();
        var a=List.of(new LogRecord(1,"TC_A","kwA","PASS",Map.of()));var b=List.of(new LogRecord(1,"TC_B","kwB","FAIL: assertion",Map.of()));
        var pool=Executors.newFixedThreadPool(2);
        try{
            var f1=pool.submit(()->writer.writeCopy(source,dir.resolve("run/a.xlsx"),a));
            var f2=pool.submit(()->writer.writeCopy(source,dir.resolve("run/b.xlsx"),b));
            f1.get();f2.get();
        }finally{pool.shutdownNow();}
        assertArrayEquals(before,Files.readAllBytes(source));
        try(var wb=WorkbookFactory.create(dir.resolve("run/a.xlsx").toFile())){
            assertEquals("TC_A",wb.getSheet("Log").getRow(1).getCell(0).getStringCellValue());
            assertEquals("kwA",wb.getSheet("Log").getRow(1).getCell(1).getStringCellValue());
        }
        try(var wb=WorkbookFactory.create(dir.resolve("run/b.xlsx").toFile())){
            assertEquals("TC_B",wb.getSheet("Log").getRow(1).getCell(0).getStringCellValue());
            assertEquals("FAIL: assertion",wb.getSheet("Log").getRow(1).getCell(2).getStringCellValue());
        }
    }
}
