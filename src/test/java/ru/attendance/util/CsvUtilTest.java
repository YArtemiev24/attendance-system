package ru.attendance.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvUtilTest {

    @Test
    void simpleValuesAreJoinedWithSemicolon() {
        assertEquals("a;b;c", CsvUtil.toLine("a", "b", "c"));
    }

    @Test
    void specialCharactersAreQuoted() {
        assertEquals("\"a;b\";\"say \"\"hi\"\"\"", CsvUtil.toLine("a;b", "say \"hi\""));
    }

    @Test
    void parseIsInverseOfToLine() {
        List<String> values = List.of("Иванов", "", "a;b", "кавычка \" внутри", "конец");
        assertEquals(values, CsvUtil.parseLine(CsvUtil.toLine(values)));
    }

    @Test
    void emptyFieldsArePreserved() {
        assertEquals(List.of("", "x", ""), CsvUtil.parseLine(";x;"));
    }
}
