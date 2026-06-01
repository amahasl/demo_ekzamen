package ru.chitaygorod.chitaigorod.util;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class ExcelParser {

    private ExcelParser() {
    }

    public static List<String[]> readExcelFile(Path filePath) throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (InputStream inputStream = Files.newInputStream(filePath)) {
            Workbook workbook = new XSSFWorkbook(inputStream);
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Iterator<Row> rowIterator = sheet.iterator();
            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                List<String> cells = new ArrayList<>();
                int lastCell = row.getLastCellNum();
                int cellIndex = 0;
                while (cellIndex < lastCell) {
                    Cell cell = row.getCell(cellIndex);
                    String value = "";
                    if (cell != null) {
                        value = formatter.formatCellValue(cell).trim();
                    }
                    cells.add(value);
                    cellIndex = cellIndex + 1;
                }
                if (!cells.isEmpty()) {
                    String[] rowData = new String[cells.size()];
                    int fillIndex = 0;
                    while (fillIndex < cells.size()) {
                        rowData[fillIndex] = cells.get(fillIndex);
                        fillIndex = fillIndex + 1;
                    }
                    boolean hasContent = false;
                    int checkIndex = 0;
                    while (checkIndex < rowData.length) {
                        if (!rowData[checkIndex].isEmpty()) {
                            hasContent = true;
                        }
                        checkIndex = checkIndex + 1;
                    }
                    if (hasContent) {
                        rows.add(rowData);
                    }
                }
            }
            workbook.close();
        }
        return rows;
    }
}
