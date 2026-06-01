package ru.chitaygorod.chitaigorod.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CsvParser {

    private CsvParser() {
    }

    public static List<String[]> readCsvFile(Path filePath) throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line = reader.readLine();
            while (line != null) {
                if (!line.trim().isEmpty()) {
                    String[] cells = parseLine(line);
                    rows.add(cells);
                }
                line = reader.readLine();
            }
        }
        return rows;
    }

    private static String[] parseLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        int index = 0;
        while (index < line.length()) {
            char character = line.charAt(index);
            if (character == '"') {
                inQuotes = !inQuotes;
            } else if (character == ';' && !inQuotes) {
                cells.add(current.toString().trim());
                current = new StringBuilder();
            } else {
                current.append(character);
            }
            index = index + 1;
        }
        cells.add(current.toString().trim());
        String[] result = new String[cells.size()];
        int cellIndex = 0;
        while (cellIndex < cells.size()) {
            result[cellIndex] = cells.get(cellIndex);
            cellIndex = cellIndex + 1;
        }
        return result;
    }

    public static boolean isHeaderRow(String[] row, String expectedFirstColumn) {
        if (row.length == 0) {
            return false;
        }
        String first = row[0].trim().toLowerCase();
        String expected = expectedFirstColumn.trim().toLowerCase();
        return first.equals(expected);
    }
}
