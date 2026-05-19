package sample;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ExcelUtils {

    public static void readExcel(String path, String sheetName, String headerName) {
        try (FileInputStream fis = new FileInputStream(path);
             Workbook wb = new XSSFWorkbook(fis)) {

            Sheet sheet = wb.getSheet(sheetName);
            Row header = sheet.getRow(0);

            int targetCol = -1;
            for (int i = 0; i < header.getLastCellNum(); i++) {
                Cell cell = header.getCell(i);
                if (cell.getStringCellValue().trim().equalsIgnoreCase(headerName)) {
                    targetCol = i;
                    break;
                }
            }

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                Cell c = row.getCell(targetCol);
                System.out.println(c.getStringCellValue().trim());
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // New helper: return all values under a header column as a list of strings
    public static List<String> getColumnValues(String path, String sheetName, String headerName) {
        List<String> values = new ArrayList<>();
        try (FileInputStream fis = new FileInputStream(path);
             Workbook wb = new XSSFWorkbook(fis)) {

            Sheet sheet = wb.getSheet(sheetName);
            if (sheet == null) return values;
            Row header = sheet.getRow(0);
            if (header == null) return values;

            int targetCol = -1;
            for (int i = 0; i < header.getLastCellNum(); i++) {
                Cell cell = header.getCell(i);
                if (cell != null && cell.getStringCellValue().trim().equalsIgnoreCase(headerName)) {
                    targetCol = i;
                    break;
                }
            }

            if (targetCol == -1) return values;

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Cell c = row.getCell(targetCol);
                if (c == null) continue;
                switch (c.getCellType()) {
                    case STRING:
                        values.add(c.getStringCellValue().trim());
                        break;
                    case NUMERIC:
                        values.add(String.valueOf(c.getNumericCellValue()));
                        break;
                    case BOOLEAN:
                        values.add(String.valueOf(c.getBooleanCellValue()));
                        break;
                    case FORMULA:
                        try {
                            values.add(c.getStringCellValue().trim());
                        } catch (Exception ex) {
                            values.add("");
                        }
                        break;
                    default:
                        break;
                }
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return values;
    }
}