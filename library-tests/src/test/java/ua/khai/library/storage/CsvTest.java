package ua.khai.library.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Рядок CSV (план тестування: ТВ-24). Клас {@code Csv} видимий лише в пакеті,
 * тому тест лежить у тому самому пакеті {@code ua.khai.library.storage}.
 */
class CsvTest {

    @Test // ТВ-24
    void joinQuotesOnlyWhereNeededAndSplitRestoresFields() {
        String line = Csv.join("978-1", "Кобзар; повне", "\"Clean\" Code", "", null);
        assertEquals("978-1;\"Кобзар; повне\";\"\"\"Clean\"\" Code\";;", line);
        assertArrayEquals(new String[] {"978-1", "Кобзар; повне", "\"Clean\" Code", "", ""}, Csv.split(line));
    }

    @Test // ТВ-24
    void unclosedQuoteGivesNull() {
        assertNull(Csv.split("978-1;\"Кобзар"));
        assertEquals(1, Csv.split("").length);
    }
}
