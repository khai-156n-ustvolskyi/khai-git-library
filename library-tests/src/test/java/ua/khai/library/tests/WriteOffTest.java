package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ua.khai.library.api.BookNotAvailableException;
import ua.khai.library.api.LibraryException;
import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.api.NotFoundException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.storage.CsvCatalogStorage;

/** Списання книг і вилучення читачів, ФВ-8 (план тестування: ТВ-15…ТВ-18). */
class WriteOffTest {

    private LibraryManagementSystem lib;

    @BeforeEach
    void setUp() {
        // тестовий каталог docs/sample: R1 має книгу 978-966-03-1, R2 — без книг
        lib = new InMemoryLibrary();
        new CsvCatalogStorage(Path.of("..", "docs", "sample")).load(lib);
    }

    @Test // ТВ-15
    void availableBookIsWrittenOff() {
        lib.removeBook("978-617-12-2");
        assertEquals(2, lib.getAllBooks().size());
        assertTrue(lib.findByTitle("Тигролови").isEmpty());
        assertThrows(NotFoundException.class, () -> lib.issueBook("978-617-12-2", "R2"));
    }

    @Test // ТВ-16
    void issuedBookCannotBeWrittenOff() {
        assertThrows(BookNotAvailableException.class, () -> lib.removeBook("978-966-03-1"));
        assertEquals(3, lib.getAllBooks().size());
        lib.returnBook("978-966-03-1", "R1");
        lib.removeBook("978-966-03-1");
        assertEquals(2, lib.getAllBooks().size());
    }

    @Test // ТВ-17
    void readerWithBooksCannotBeRemoved() {
        LibraryException e = assertThrows(LibraryException.class, () -> lib.removeReader("R1"));
        assertTrue(e.getMessage().contains("книг на руках — 1"), e.getMessage());
        lib.removeReader("R2");
        assertEquals(1, lib.getAllReaders().size());
    }

    @Test // ТВ-18
    void unknownBookOrReaderGivesNotFound(@TempDir Path dir) {
        assertThrows(NotFoundException.class, () -> lib.removeBook("000"));
        assertThrows(NotFoundException.class, () -> lib.removeReader("R9"));
        // після списання каталог зберігається без списаної книги
        lib.removeBook("978-0-13-3");
        new CsvCatalogStorage(dir).save(lib);
        LibraryManagementSystem loaded = new InMemoryLibrary();
        new CsvCatalogStorage(dir).load(loaded);
        assertEquals(2, loaded.getAllBooks().size());
    }
}
