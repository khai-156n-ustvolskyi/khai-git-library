package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ua.khai.library.api.Book;
import ua.khai.library.api.BookNotAvailableException;
import ua.khai.library.api.LibraryException;
import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.api.NotFoundException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;

/** Наскрізні сценарії бібліотекаря (план тестування: ТВ-01…ТВ-06). */
class LibraryScenarioTest {

    private LibraryManagementSystem lib;

    @BeforeEach
    void setUp() {
        lib = new InMemoryLibrary();
        lib.addBook(new SimpleBook("978-966-03-1", "Кобзар", "Тарас Шевченко", 1840));
        lib.addBook(new SimpleBook("978-617-12-2", "Тигролови", "Іван Багряний", 1944));
        lib.registerReader(new SimpleReader("R1", "Іван Петренко", "Харків", "+380000000001"));
        lib.registerReader(new SimpleReader("R2", "Ольга Коваль", "Харків", "olha@example.com"));
    }

    @Test // ТВ-01
    void issueAndReturnCycleRestoresAvailability() {
        lib.issueBook("978-966-03-1", "R1");
        assertEquals(1, lib.findAvailable().size());
        lib.returnBook("978-966-03-1", "R1");
        assertEquals(2, lib.findAvailable().size());
        assertTrue(lib.getAllReaders().stream().allMatch(r -> r.getBorrowedBooks().isEmpty()));
    }

    @Test // ТВ-02
    void bookTakenByAnotherReaderCannotBeIssued() {
        lib.issueBook("978-966-03-1", "R1");
        assertThrows(BookNotAvailableException.class, () -> lib.issueBook("978-966-03-1", "R2"));
    }

    @Test // ТВ-03
    void returnByWrongReaderIsRejected() {
        lib.issueBook("978-966-03-1", "R1");
        assertThrows(LibraryException.class, () -> lib.returnBook("978-966-03-1", "R2"));
        assertFalse(lib.findByTitle("Кобзар").get(0).isAvailable());
    }

    @Test // ТВ-04
    void unknownBookOrReaderGivesNotFound() {
        assertThrows(NotFoundException.class, () -> lib.issueBook("000", "R1"));
        assertThrows(NotFoundException.class, () -> lib.issueBook("978-966-03-1", "R9"));
    }

    @Test // ТВ-05
    void searchIgnoresCaseAndFindsByYear() {
        List<Book> byTitle = lib.findByTitle("кОбЗ");
        assertEquals(1, byTitle.size());
        assertEquals("Тигролови", lib.findByAuthor("БАГРЯН").get(0).getTitle());
        assertEquals(1, lib.findByYear(1944).size());
    }

    @Test // ТВ-06
    void invalidYearIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SimpleBook("1", "Назва", "Автор", 1200));
    }
}
