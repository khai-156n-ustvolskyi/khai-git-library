package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import ua.khai.library.core.Loan;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.LoanReport;
import ua.khai.library.core.LoanReport.Count;

/** Звіти за журналом видач, ФВ-10 (план тестування: ТВ-29…ТВ-31). Без підміни класів. */
class LoanReportTest {

    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);

    /** Журнал із видачами: R1 — 3 (1, 10, 20 листопада), R2 — 2 (10 листопада, 1 грудня), R3 — 1 (20 листопада). */
    private static LoanJournal journal() {
        LoanJournal j = new LoanJournal(Clock.fixed(NOV_1.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC));
        j.restore(List.of(
                loan("978-1", "R1", 1), loan("978-2", "R1", 10), loan("978-1", "R1", 20),
                loan("978-1", "R2", 10), loan("978-3", "R2", 31),
                loan("978-2", "R3", 20)));
        return j;
    }

    private static Loan loan(String isbn, String reader, int dayFromNov1) {
        LocalDate d = NOV_1.plusDays(dayFromNov1 - 1);
        return new Loan(isbn, reader, d, d.plusDays(14), null);
    }

    @Test // ТВ-29
    void issuesPerBookSortedByCountThenIsbn() {
        assertEquals(List.of(new Count("978-1", 3), new Count("978-2", 2), new Count("978-3", 1)),
                new LoanReport(journal()).issuesPerBook());
        assertTrue(new LoanReport(new LoanJournal(Clock.systemUTC())).issuesPerBook().isEmpty());
    }

    @Test // ТВ-30
    void topReadersCountsOnlyLoansInsidePeriodInclusive() {
        LoanReport r = new LoanReport(journal());
        assertEquals(List.of(new Count("R1", 3), new Count("R2", 1), new Count("R3", 1)),
                r.topReaders(NOV_1, LocalDate.of(2026, 11, 30), 5));        // видача R2 1 грудня — поза періодом
        assertEquals(List.of(new Count("R1", 2), new Count("R2", 1)),
                r.topReaders(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 20), 2));
        assertTrue(r.topReaders(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), 5).isEmpty());
    }

    @Test // ТВ-31
    void wrongPeriodOrLimitIsRejected() {
        LoanReport r = new LoanReport(journal());
        assertThrows(IllegalArgumentException.class, () -> r.topReaders(LocalDate.of(2026, 12, 1), NOV_1, 5));
        assertThrows(IllegalArgumentException.class, () -> r.topReaders(NOV_1, NOV_1, 0));
        assertThrows(NullPointerException.class, () -> new LoanReport(null));
    }
}
