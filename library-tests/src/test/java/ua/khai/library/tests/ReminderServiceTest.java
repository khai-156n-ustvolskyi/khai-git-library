package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.api.NotificationChannel;
import ua.khai.library.api.NotificationException;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.ReminderService;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;

/**
 * Нагадування, ФВ-11 (план тестування: ТВ-36…ТВ-40). Канал повідомлень і систему замінено макетами Mockito,
 * журнал — справжній, з годинником на 18.11.2026.
 */
@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 18);
    private static final LocalDate DUE = DAY.plusDays(14);

    // Макети замінних класів (Розробник-2)
    @Mock
    private NotificationChannel channel;
    @Mock
    private LibraryManagementSystem library;

    private LoanJournal journal;
    private ReminderService service;

    @BeforeEach
    void setUp() {
        journal = new LoanJournal(Clock.fixed(DAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC));
        // Макет системи повертає трьох читачів (R3 без контакту) і дві книги (Розробник-2)
        lenient().when(library.getAllReaders()).thenReturn(List.of(
                new SimpleReader("R1", "Іван Петренко", "", "+380000000001"),
                new SimpleReader("R2", "Олена Коваль", "", "olena@example.com"),
                new SimpleReader("R3", "Петро Сидоренко", "", "")));
        lenient().when(library.getAllBooks()).thenReturn(List.of(
                new SimpleBook("978-1", "Кобзар", "Тарас Шевченко", 1840),
                new SimpleBook("978-2", "Тигролови", "Іван Багряний", 1944)));
        service = new ReminderService(library, journal, channel);
    }

    @ParameterizedTest(name = "{0}: днів після терміну {1} → нагадувань {2}") // ТВ-36
    @CsvSource({
        "день терміну,     0, 0",
        "наступний день,   1, 1",
        "через 10 днів,   10, 1",
    })
    void remindsOnlyAfterDueDate(String label, int daysAfterDue, int expected) {
        journal.open("978-1", "R1");
        ReminderService.Result r = service.remind(DUE.plusDays(daysAfterDue));
        assertEquals(new ReminderService.Result(expected, 0, 0), r);
        verify(channel, times(expected)).send(eq("+380000000001"), anyString());
    }

    @Test // ТВ-37
    void messageNamesReaderBookDueDateAndDaysOverdue() {
        journal.open("978-2", "R2");
        service.remind(DUE.plusDays(8));
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(channel).send(eq("olena@example.com"), text.capture());
        assertEquals("Олена Коваль, книгу «Тигролови» треба було повернути до 2026-12-02 (прострочено днів: 8)."
                + " Поверніть її, будь ласка, до бібліотеки.", text.getValue());
    }

    @Test // ТВ-38
    void readerWithoutContactIsSkippedAndReturnedBookIsIgnored() {
        journal.open("978-1", "R3");
        journal.open("978-2", "R1");
        journal.close("978-2", "R1");
        assertEquals(new ReminderService.Result(0, 1, 0), service.remind(DUE.plusDays(5)));
        verifyNoInteractions(channel);
    }

    @Test // ТВ-39
    void channelFailureForOneReaderDoesNotStopOthers() {
        // Макет каналу відмовляє для першого читача (Розробник-2)
        doThrow(new NotificationException("SMS-шлюз недоступний")).when(channel).send(eq("+380000000001"), anyString());
        journal.open("978-1", "R1");
        journal.open("978-2", "R2");
        assertEquals(new ReminderService.Result(1, 0, 1), service.remind(DUE.plusDays(1)));
        verify(channel).send(eq("olena@example.com"), anyString());
    }

    @Test // ТВ-40
    void nothingOverdueSendsNothingAndNullDependenciesAreRejected() {
        journal.open("978-1", "R1");
        assertEquals(new ReminderService.Result(0, 0, 0), service.remind(DAY));
        verifyNoInteractions(channel);
        assertThrows(NullPointerException.class, () -> new ReminderService(library, journal, null));
    }
}
