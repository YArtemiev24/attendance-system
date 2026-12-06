package ru.attendance.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Простой разбор и формирование строк CSV.
 * Разделитель — точка с запятой (так файл корректно открывается в русской версии Excel).
 * Значения, содержащие разделитель, кавычки или перевод строки, заключаются в кавычки.
 */
public final class CsvUtil {

    public static final char SEPARATOR = ';';
    private static final char QUOTE = '"';

    private CsvUtil() {
    }

    public static String toLine(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(SEPARATOR);
            sb.append(escape(values.get(i)));
        }
        return sb.toString();
    }

    public static String toLine(String... values) {
        return toLine(List.of(values));
    }

    static String escape(String value) {
        if (value == null) return "";
        boolean needQuotes = value.indexOf(SEPARATOR) >= 0 || value.indexOf(QUOTE) >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        if (!needQuotes) return value;
        return QUOTE + value.replace("\"", "\"\"") + QUOTE;
    }

    public static List<String> parseLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == QUOTE) {
                    if (i + 1 < line.length() && line.charAt(i + 1) == QUOTE) {
                        current.append(QUOTE);
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == QUOTE) {
                inQuotes = true;
            } else if (c == SEPARATOR) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result;
    }
}
