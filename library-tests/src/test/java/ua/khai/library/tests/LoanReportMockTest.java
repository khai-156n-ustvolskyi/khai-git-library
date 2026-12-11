package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ua.khai.library.core.Loan;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.LoanReport;

/**
 * Звіти ФВ-10 (ЛП5) з макетом журналу видач (план тестування: ТВ-43): макет повертає заданий список видач,
 * тест перебирає набори вхідних параметрів періоду й кількості.
 */
@ExtendWith(MockitoExtension.class)
class LoanReportMockTest {

    // Макет журналу видач (Розробник-2)
    @Mock
    private LoanJournal journal;

    private LoanReport report;

    private static Loan loan(String reader, String date) {
        LocalDate d = LocalDate.parse(date);
        return new Loan("978-1", reader, d, d.plusDays(14), null);
    }

    @BeforeEach
    void setUp() {
        // Журнал: R1 — 3 видачі, R2 — 2, R3 — 1 (Розробник-2)
        when(journal.all()).thenReturn(List.of(
                loan("R1", "2026-11-01"), loan("R1", "2026-11-10"), loan("R1", "2026-11-20"),
                loan("R2", "2026-11-10"), loan("R2", "2026-12-01"),
                loan("R3", "2026-11-20")));
        report = new LoanReport(journal);
    }

    @ParameterizedTest(name = "{0} — {1}, не більше {2} → {3}") // ТВ-43
    @CsvSource({
        "2026-11-01, 2026-11-30, 5, R1=3;R2=1;R3=1",
        "2026-11-10, 2026-11-20, 2, R1=2;R2=1",
        "2026-11-20, 2026-11-20, 5, R1=1;R3=1",
        "2026-12-01, 2026-12-31, 1, R2=1",
        "2026-10-01, 2026-10-31, 5, ''",
    })
    void topReadersForPeriod(String from, String to, int limit, String expected) {
        String actual = report.topReaders(LocalDate.parse(from), LocalDate.parse(to), limit).stream()
                .map(c -> c.key() + "=" + c.count()).collect(Collectors.joining(";"));
        assertEquals(expected, actual);
        verify(journal).all();
    }
}
