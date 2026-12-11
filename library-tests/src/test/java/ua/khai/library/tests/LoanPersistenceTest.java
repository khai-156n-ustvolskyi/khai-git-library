package ua.khai.library.tests;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ua.khai.library.api.StorageException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.core.Loan;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;
import ua.khai.library.storage.CsvCatalogStorage;

/** Збереження журналу видач у каталозі, #29 (план тестування: ТВ-32…ТВ-34). */
class LoanPersistenceTest {

    @TempDir
    Path dir;

    private static LoanJournal journalOn(LocalDate day) {
        return new LoanJournal(Clock.fixed(day.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC));
    }

    private static InMemoryLibrary sample(LoanJournal journal) {
        InMemoryLibrary lib = new InMemoryLibrary(journal);
        lib.addBook(new SimpleBook("978-1", "Кобзар", "Тарас Шевченко", 1840));
        lib.addBook(new SimpleBook("978-2", "Тигролови", "Іван Багряний", 1944));
        lib.registerReader(new SimpleReader("R1", "Іван", "", ""));
        lib.issueBook("978-1", "R1");
        lib.returnBook("978-1", "R1");
        lib.issueBook("978-2", "R1");
        return lib;
    }

    @Test // ТВ-32
    void journalDatesSurviveSaveAndLoadOnAnotherDay() {
        LocalDate nov18 = LocalDate.of(2026, 11, 18);
        LoanJournal saved = journalOn(nov18);
        new CsvCatalogStorage(dir, saved).save(sample(saved));

        LoanJournal loaded = journalOn(LocalDate.of(2026, 12, 10));
        new CsvCatalogStorage(dir, loaded).load(new InMemoryLibrary(loaded));
        assertEquals(saved.all(), loaded.all());
        assertEquals(new Loan("978-2", "R1", nov18, nov18.plusDays(14), null), loaded.overdue().get(0));
    }

    @Test // ТВ-33
    void catalogWithoutLoansFileStillLoads() {
        LocalDate nov18 = LocalDate.of(2026, 11, 18);
        LoanJournal j = journalOn(nov18);
        new CsvCatalogStorage(dir).save(sample(j));                   // без журналу: loans.csv немає
        assertTrue(Files.notExists(dir.resolve("loans.csv")));
        LoanJournal loaded = journalOn(LocalDate.of(2026, 12, 10));
        new CsvCatalogStorage(dir, loaded).load(new InMemoryLibrary(loaded));
        assertEquals(1, loaded.all().size());                          // відкрита видача з датою завантаження
        assertEquals(LocalDate.of(2026, 12, 10), loaded.all().get(0).issued());
    }

    @Test // ТВ-34
    void brokenDateInLoansFileLeavesSystemEmpty() throws IOException {
        LoanJournal j = journalOn(LocalDate.of(2026, 11, 18));
        new CsvCatalogStorage(dir, j).save(sample(j));
        Files.writeString(dir.resolve("loans.csv"), "isbn;reader;issued;due;returned\n978-2;R1;18.11.2026;2026-12-02;\n", UTF_8);
        LoanJournal loaded = journalOn(LocalDate.of(2026, 12, 10));
        InMemoryLibrary lib = new InMemoryLibrary(loaded);
        StorageException e = assertThrows(StorageException.class, () -> new CsvCatalogStorage(dir, loaded).load(lib));
        assertTrue(e.getMessage().contains("loans.csv"), e.getMessage());
        assertTrue(lib.getAllBooks().isEmpty());
        assertTrue(loaded.all().isEmpty());
    }
}
