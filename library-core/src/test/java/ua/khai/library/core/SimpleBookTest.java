package ua.khai.library.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SimpleBookTest {

    @Test
    void newBookIsAvailableAndFieldsAreTrimmed() {
        SimpleBook b = new SimpleBook(" 111 ", " Кобзар ", "Шевченко", 1840);
        assertTrue(b.isAvailable());
        assertEquals("111", b.getIsbn());
        assertEquals("Кобзар", b.getTitle());
    }

    @Test
    void emptyFieldsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SimpleBook("", "Назва", "Автор", 2000));
        assertThrows(IllegalArgumentException.class, () -> new SimpleBook("1", " ", "Автор", 2000));
        assertThrows(IllegalArgumentException.class, () -> new SimpleBook("1", "Назва", null, 2000));
    }

    @Test
    void impossibleYearIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SimpleBook("1", "Назва", "Автор", 1200));
        assertThrows(IllegalArgumentException.class, () -> new SimpleBook("1", "Назва", "Автор", 3000));
    }

    @Test
    void booksAreEqualByIsbnOnly() {
        assertEquals(new SimpleBook("1", "A", "B", 2000), new SimpleBook("1", "C", "D", 2001));
        assertNotEquals(new SimpleBook("1", "A", "B", 2000), new SimpleBook("2", "A", "B", 2000));
    }
}
