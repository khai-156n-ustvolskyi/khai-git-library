package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import ua.khai.library.core.Loan;
import ua.khai.library.core.LoanJournal;

/**
 * Журнал видач, ФВ-9 (план тестування: ТВ-20…ТВ-23). Незалежний клас: годинник передається
 * через конструктор, тому в тесті це звичайний {@link Clock#fixed} з JDK, а не підмінений клас.
 */
class LoanJournalTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 18);

    private static LoanJournal journalOn(LocalDate day) {
        return new LoanJournal(Clock.fixed(day.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC));
    }

    @Test // ТВ-20
    void openRecordsTodayAndDueDateInFourteenDays() {
        Loan loan = journalOn(DAY).open("978-1", "R1");
        assertEquals(DAY, loan.issued());
        assertEquals(LocalDate.of(2026, 12, 2), loan.due());
        assertNull(loan.returned());
        assertTrue(loan.isOpen());
    }

    @Test // ТВ-21
    void closeRecordsReturnDateAndKeepsHistory() {
        LoanJournal journal = journalOn(DAY);
        journal.open("978-1", "R1");
        Loan closed = journal.close("978-1", "R1");
        assertEquals(DAY, closed.returned());
        assertFalse(closed.isOpen());
        assertEquals(List.of(closed), journal.all());
    }

    @Test // ТВ-22
    void loanIsOverdueOnlyAfterDueDate() {
        LoanJournal journal = journalOn(DAY);
        Loan loan = journal.open("978-1", "R1");
        assertTrue(journal.overdueOn(loan.due()).isEmpty());                 // 14-й день — ще вчасно
        assertEquals(List.of(loan), journal.overdueOn(loan.due().plusDays(1)));
        assertTrue(journal.overdue().isEmpty());                             // на сьогодні — не прострочено
        journal.close("978-1", "R1");
        assertTrue(journal.overdueOn(loan.due().plusDays(30)).isEmpty());   // повернена книга не прострочена
    }

    @Test // ТВ-23
    void closeWithoutOpenLoanFailsAndNullClockIsRejected() {
        LoanJournal journal = journalOn(DAY);
        journal.open("978-1", "R1");
        assertThrows(IllegalStateException.class, () -> journal.close("978-1", "R2"));
        assertThrows(IllegalStateException.class, () -> journal.close("978-2", "R1"));
        assertThrows(NullPointerException.class, () -> new LoanJournal(null));
    }
}
