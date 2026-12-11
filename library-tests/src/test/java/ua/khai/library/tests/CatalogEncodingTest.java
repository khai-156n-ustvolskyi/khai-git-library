package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ua.khai.library.api.StorageException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.storage.CsvCatalogStorage;

/** Каталог не в UTF-8, ФВ-7 (план тестування: ТВ-27, дефект #26). */
class CatalogEncodingTest {

    @TempDir
    Path dir;

    @Test // ТВ-27
    void windows1251CatalogGivesClearMessage() throws IOException {
        Charset cp1251 = Charset.forName("windows-1251");
        Files.writeString(dir.resolve("readers.csv"), "id;name;address;contact\nR1;Іван Петренко;Харків;\n", cp1251);
        Files.writeString(dir.resolve("books.csv"), "isbn;title;author;year;reader\n", cp1251);
        InMemoryLibrary lib = new InMemoryLibrary();
        StorageException e = assertThrows(StorageException.class, () -> new CsvCatalogStorage(dir).load(lib));
        assertTrue(e.getMessage().contains("не в кодуванні UTF-8"), e.getMessage());
        assertTrue(lib.getAllReaders().isEmpty());
    }
}
