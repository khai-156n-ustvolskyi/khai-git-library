package ua.khai.library.app;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ua.khai.library.api.CatalogStorage;
import ua.khai.library.api.StorageException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.LoanReport;
import ua.khai.library.core.ReminderService;

/**
 * Консоль Main (ЛП4, ЛП5, ЛП6) з макетами сховища, фабрики сховища і сервісу нагадувань
 * (план тестування: ТВ-44…ТВ-46). Вивід перевіряється через клас-обгортку {@link ConsoleSession}.
 */
@ExtendWith(MockitoExtension.class)
class MainMockTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    // Макети замінних класів (Розробник-1)
    @Mock
    private CatalogStorage storage;
    @Mock
    private Function<Path, CatalogStorage> storages;
    @Mock
    private ReminderService reminders;

    private final ConsoleSession console = new ConsoleSession();
    private InMemoryLibrary library;
    private Main main;

    @BeforeEach
    void setUp() {
        LoanJournal journal = new LoanJournal(Clock.fixed(DAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC));
        library = new InMemoryLibrary(journal);
        main = new Main(library, journal, new LoanReport(journal), reminders, storages, console.out());
    }

    @Test // ТВ-44
    void saveUsesStorageCreatedForTypedDirectory() {
        // Фабрика повертає макет сховища для каталогу «cat» (Розробник-1)
        when(storages.apply(Path.of("cat"))).thenReturn(storage);
        String out = console.run(main, "save cat");
        verify(storage).save(library);
        assertTrue(out.contains("Каталог збережено: cat"), out);
    }

    @Test // ТВ-45
    void storageErrorIsShownAndConsoleKeepsWorking() {
        // Макет сховища кидає помилку під час завантаження (Розробник-1)
        when(storages.apply(any())).thenReturn(storage);
        doThrow(new StorageException("Файл не знайдено: x\\readers.csv")).when(storage).load(library);
        String out = console.run(main, "load x", "books");
        assertTrue(out.contains("Помилка: Файл не знайдено: x\\readers.csv"), out);
        assertTrue(out.contains("(нічого не знайдено)"), out);
    }

    @ParameterizedTest(name = "«{0}» → remind({1})") // ТВ-46
    @CsvSource({
        "remind,             2026-12-10",
        "remind 2026-12-20,  2026-12-20",
    })
    void remindPassesDateAndPrintsResult(String command, String expectedDate) {
        // Макет сервісу повертає підсумок розсилки (Розробник-1)
        when(reminders.remind(LocalDate.parse(expectedDate))).thenReturn(new ReminderService.Result(2, 1, 0));
        String out = console.run(main, command);
        verify(reminders).remind(LocalDate.parse(expectedDate));
        assertTrue(out.contains("Надіслано: 2, без контакту: 1, помилок: 0"), out);
    }
}
