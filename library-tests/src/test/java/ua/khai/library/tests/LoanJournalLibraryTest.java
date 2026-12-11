package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import ua.khai.library.api.BookNotAvailableException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.core.Loan;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;

/**
 * Залежний клас {@code InMemoryLibrary} з реальним журналом, отриманим через конструктор
 * (план тестування: ТВ-26). Підміни класів немає: обидва об'єкти — робочі реалізації.
 */
class LoanJournalLibraryTest {

    @Test // ТВ-26
    void issueAndReturnAreRecordedInInjectedJournal() {
        LocalDate day = LocalDate.of(2026, 11, 18);
        LoanJournal journal = new LoanJournal(Clock.fixed(day.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC));
        InMemoryLibrary lib = new InMemoryLibrary(journal);
        assertSame(journal, lib.getJournal());
        lib.addBook(new SimpleBook("978-1", "Кобзар", "Тарас Шевченко", 1840));
        lib.registerReader(new SimpleReader("R1", "Іван", "", ""));
        lib.registerReader(new SimpleReader("R2", "Олена", "", ""));

        lib.issueBook("978-1", "R1");
        assertThrows(BookNotAvailableException.class, () -> lib.issueBook("978-1", "R2"));
        assertEquals(1, journal.all().size());                    // невдала видача в журнал не потрапляє
        assertEquals(1, journal.overdueOn(day.plusDays(15)).size());

        lib.returnBook("978-1", "R1");
        Loan loan = journal.all().get(0);
        assertEquals(new Loan("978-1", "R1", day, day.plusDays(14), day), loan);
        assertTrue(journal.overdueOn(day.plusDays(15)).isEmpty());
    }
}
