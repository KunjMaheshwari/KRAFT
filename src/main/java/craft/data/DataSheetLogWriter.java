package craft.data;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Writes execution log rows to a run-owned workbook copy; never mutates the reference workbook. */
public final class DataSheetLogWriter {
    public Path writeCopy(Path source, Path destination, List<LogRecord> records) {
        Objects.requireNonNull(source); Objects.requireNonNull(destination); Objects.requireNonNull(records);
        Path src=source.toAbsolutePath().normalize(), dst=destination.toAbsolutePath().normalize();
        if (src.equals(dst)) throw new DataTableException("Refusing to write execution logs into the source DataSheet workbook");
        Path staged=null;
        try {
            Files.createDirectories(dst.getParent());
            String filename=dst.getFileName().toString();int dot=filename.lastIndexOf('.');
            String suffix=dot<0?".xlsx":filename.substring(dot);
            staged=Files.createTempFile(dst.getParent(),".craft-datasheet-log-",suffix);
            Files.copy(src, staged, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Workbook wb;
            try (InputStream in=Files.newInputStream(staged)) { wb=WorkbookFactory.create(in); }
            try (wb) {
                Sheet sheet=wb.getSheet(CraftDataTable.LOG_SHEET);
                if (sheet==null) throw new DataTableException("Cannot write DataSheet Log: worksheet 'Log' is missing from '"+src+"'");
                Row header=sheet.getRow(0);
                if(header==null)throw new DataTableException("Cannot write DataSheet Log: header row is missing from '"+src+"'");
                Map<String,Integer> cols=new HashMap<>();DataFormatter fmt=new DataFormatter();
                for(int i=0;i<header.getLastCellNum();i++){var cell=header.getCell(i);if(cell!=null){String name=fmt.formatCellValue(cell);if(!name.isBlank()&&cols.putIfAbsent(name,i)!=null)throw new DataTableException("Cannot write DataSheet Log: duplicate header '"+name+"' at worksheet 'Log', Excel row 1, workbook '"+src+"'");}}
                for(String name:List.of("TestCase_Name","Keyword","Description"))
                    if(!cols.containsKey(name))throw new DataTableException("Cannot write DataSheet Log: required header '"+name+"' missing in '"+src+"'");
                int rowIndex=Math.max(sheet.getLastRowNum()+1,1);
                for(LogRecord record:records){Row row=sheet.createRow(rowIndex++);
                    row.createCell(cols.get("TestCase_Name")).setCellValue(record.testCaseName());
                    row.createCell(cols.get("Keyword")).setCellValue(record.keyword());
                    row.createCell(cols.get("Description")).setCellValue(record.description());
                }
                try(OutputStream out=Files.newOutputStream(staged)){wb.write(out);}
            }
            try {
                Files.move(staged,dst,java.nio.file.StandardCopyOption.ATOMIC_MOVE,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(staged,dst,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return dst;
        } catch (IOException e) { throw new DataTableException("Failed to persist DataSheet execution Log copy '"+dst+"'",e); }
        finally { if(staged!=null)try{Files.deleteIfExists(staged);}catch(IOException ignored){} }
    }
}
