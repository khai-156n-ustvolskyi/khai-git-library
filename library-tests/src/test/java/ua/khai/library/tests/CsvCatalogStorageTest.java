package ua.khai.library.tests;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ua.khai.library.api.Book;
import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.api.StorageException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;
import ua.khai.library.storage.CsvCatalogStorage;

/** Збереження каталогу у CSV, ФВ-7 (план тестування: ТВ-07…ТВ-13). */
class CsvCatalogStorageTest {

    @TempDir
    Path dir;

    private static LibraryManagementSystem sample() {
        LibraryManagementSystem lib = new InMemoryLibrary();
        lib.addBook(new SimpleBook("978-966-03-1", "Кобзар; повне видання", "Тарас Шевченко", 1840));
        lib.addBook(new SimpleBook("978-0-13-3", "\"Clean\" Code", "Robert Martin", 2008));
        lib.registerReader(new SimpleReader("R1", "Іван Петренко", "Харків; вул. Сумська, 1", "+380000000001"));
        lib.issueBook("978-0-13-3", "R1");
        return lib;
    }

    @Test // ТВ-07
    void roundTripKeepsBooksReadersAndSpecialCharacters() {
        new CsvCatalogStorage(dir).save(sample());
        LibraryManagementSystem loaded = new InMemoryLibrary();
        new CsvCatalogStorage(dir).load(loaded);
        assertEquals(2, loaded.getAllBooks().size());
        assertEquals("Кобзар; повне видання", loaded.findByYear(1840).get(0).getTitle());
        assertEquals("\"Clean\" Code", loaded.findByYear(2008).get(0).getTitle());
        assertEquals("Харків; вул. Сумська, 1", loaded.getAllReaders().get(0).getAddress());
    }

    @Test // ТВ-08
    void issuedStateIsRestored() {
        new CsvCatalogStorage(dir).save(sample());
        LibraryManagementSystem loaded = new InMemoryLibrary();
        new CsvCatalogStorage(dir).load(loaded);
        Book code = loaded.findByYear(2008).get(0);
        assertFalse(code.isAvailable());
        assertEquals(1, loaded.findAvailable().size());
        assertEquals(code, loaded.getAllReaders().get(0).getBorrowedBooks().get(0));
    }

    @Test // ТВ-09
    void emptyLibraryRoundTrip() {
        new CsvCatalogStorage(dir).save(new InMemoryLibrary());
        LibraryManagementSystem loaded = new InMemoryLibrary();
        new CsvCatalogStorage(dir).load(loaded);
        assertTrue(loaded.getAllBooks().isEmpty());
        assertTrue(loaded.getAllReaders().isEmpty());
    }

    @Test // ТВ-10
    void missingFileGivesStorageException() {
        StorageException e = assertThrows(StorageException.class,
                () -> new CsvCatalogStorage(dir.resolve("немає")).load(new InMemoryLibrary()));
        assertTrue(e.getMessage().startsWith("Файл не знайдено"));
    }

    @Test // ТВ-11
    void wrongFieldCountGivesLineNumber() throws IOException {
        new CsvCatalogStorage(dir).save(sample());
        Files.writeString(dir.resolve("books.csv"), "isbn;title;author;year;reader\n1;2;3\n", UTF_8);
        StorageException e = assertThrows(StorageException.class,
                () -> new CsvCatalogStorage(dir).load(new InMemoryLibrary()));
        assertEquals("books.csv, рядок 2: очікується полів — 5", e.getMessage());
    }

    @Test // ТВ-12
    void loadIntoNonEmptyLibraryIsRejected() {
        new CsvCatalogStorage(dir).save(sample());
        assertThrows(StorageException.class, () -> new CsvCatalogStorage(dir).load(sample()));
    }

    @Test // ТВ-13: пошкоджений файл не повинен лишати систему наполовину завантаженою
    void corruptedBookLeavesLibraryEmpty() throws IOException {
        new CsvCatalogStorage(dir).save(sample());
        Files.writeString(dir.resolve("books.csv"),
                "isbn;title;author;year;reader\n978-1;Назва;Автор;1200;\n", UTF_8);
        LibraryManagementSystem target = new InMemoryLibrary();
        assertThrows(StorageException.class, () -> new CsvCatalogStorage(dir).load(target));
        assertTrue(target.getAllReaders().isEmpty(), "читачі не мають лишитися після невдалого завантаження");
        assertTrue(target.getAllBooks().isEmpty());
    }
}
