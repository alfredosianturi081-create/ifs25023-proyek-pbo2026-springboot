package org.delcom.ifs25023springbootagristock.adapter.ai;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonTest {

    @Test
    void parsesScalarsAndWhitespace() {
        assertEquals(Boolean.TRUE, Json.parse(" true "));
        assertEquals(Boolean.FALSE, Json.parse("false"));
        assertNull(Json.parse("null"));
        assertEquals(new BigDecimal("42"), Json.parse("42"));
        assertEquals(new BigDecimal("-3.5"), Json.parse("-3.5"));
        assertEquals(new BigDecimal("1E+3"), Json.parse("1e3"));
        assertEquals("halo", Json.parse("\"halo\""));
    }

    @Test
    void parsesNestedObjectsAndArrays() {
        Object parsed = Json.parse("{ \"a\" : [1, \"x\", {\"b\": null}], \"c\": {}, \"d\": [] }");
        Map<?, ?> map = (Map<?, ?>) parsed;
        List<?> a = (List<?>) map.get("a");
        assertEquals(3, a.size());
        assertEquals("x", a.get(1));
        assertNull(((Map<?, ?>) a.get(2)).get("b"));
        assertTrue(((Map<?, ?>) map.get("c")).isEmpty());
        assertTrue(((List<?>) map.get("d")).isEmpty());
    }

    @Test
    void parsesStringEscapes() {
        String json = "\"a\\\"b\\\\c\\/d\\ne\\rf\\tg\\bh\\fi\\u0041\"";
        assertEquals("a\"b\\c/d\ne\rf\tg\bh\fiA", Json.parse(json));
    }

    @Test
    void rejectsMalformedJson() {
        String[] bad = {
                "", "   ", "{", "[1", "[1,", "{\"a\"", "{\"a\":", "{\"a\":1", "{a:1}", "{\"a\" 1}", "[1 2]",
                "\"abc", "\"a\\q\"", "\"\\u12", "\"\\uZZZZ\"", "-", "abc", "1 2", "tru", "{} x"
        };
        for (String text : bad) {
            assertThrows(IllegalArgumentException.class, () -> Json.parse(text), text);
        }
    }

    @Test
    void quoteEscapesSpecialCharacters() {
        assertEquals("\"a\\\"b\\\\\\n\\r\\t\\u0001z\"", Json.quote("a\"b\\\n\r\t\001z"));
        assertEquals("\"\"", Json.quote(""));
        assertEquals("a\"b", Json.parse(Json.quote("a\"b")));
    }
}
