package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import ua.khai.library.api.Book;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;

/** Читач, ФВ-2 (план тестування: ТВ-25). Незалежний клас, перевіряється без системи. */
class SimpleReaderTest {

    @Test // ТВ-25
    void fieldsAreTrimmedAndOptionalFieldsMayBeEmpty() {
        SimpleReader r = new SimpleReader(" R1 ", " Іван ", null, null);
        assertEquals("R1", r.getId());
        assertEquals("Іван", r.getName());
        assertEquals("", r.getAddress());
        assertEquals("", r.getContact());
        assertThrows(IllegalArgumentException.class, () -> new SimpleReader("R2", " ", "", ""));
    }

    @Test // ТВ-25
    void borrowedListIsReadOnlyCopyOfState() {
        SimpleReader r = new SimpleReader("R1", "Іван", "", "");
        Book b = new SimpleBook("978-1", "Кобзар", "Тарас Шевченко", 1840);
        r.addBorrowedBook(b);
        assertThrows(UnsupportedOperationException.class, () -> r.getBorrowedBooks().clear());
        assertTrue(r.removeBorrowedBook(b));
        assertFalse(r.removeBorrowedBook(b));
        assertEquals("R1 | Іван | книг на руках: 0", r.toString());
    }
}
