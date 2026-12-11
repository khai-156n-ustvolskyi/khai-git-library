package ua.khai.library.tests;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ua.khai.library.api.BookNotAvailableException;
import ua.khai.library.api.LibraryException;
import ua.khai.library.api.NotFoundException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;

/**
 * Залежний клас InMemoryLibrary (ЛП4) з макетом журналу видач (план тестування: ТВ-41, ТВ-42):
 * перевіряється, які виклики система робить у журнал.
 */
@ExtendWith(MockitoExtension.class)
class LibraryJournalMockTest {

    // Макет журналу видач (Розробник-2)
    @Mock
    private LoanJournal journal;

    private InMemoryLibrary library;

    @BeforeEach
    void setUp() {
        library = new InMemoryLibrary(journal);
        library.addBook(new SimpleBook("978-1", "Кобзар", "Тарас Шевченко", 1840));
        library.registerReader(new SimpleReader("R1", "Іван Петренко", "", ""));
        library.registerReader(new SimpleReader("R2", "Олена Коваль", "", ""));
    }

    @Test // ТВ-41
    void issueAndReturnAreWrittenToJournalExactlyOnce() {
        library.issueBook("978-1", "R1");
        assertThrows(BookNotAvailableException.class, () -> library.issueBook("978-1", "R2"));
        assertThrows(LibraryException.class, () -> library.returnBook("978-1", "R2"));
        library.returnBook("978-1", "R1");
        verify(journal).open("978-1", "R1");
        verify(journal).close("978-1", "R1");
        verifyNoMoreInteractions(journal);
    }

    @ParameterizedTest(name = "видача {0} читачу {1} → NotFoundException, журнал не змінено") // ТВ-42
    @CsvSource({
        "978-9, R1",
        "978-1, R9",
    })
    void failedIssueDoesNotTouchJournal(String isbn, String reader) {
        assertThrows(NotFoundException.class, () -> library.issueBook(isbn, reader));
        verify(journal, never()).open(anyString(), anyString());
        verifyNoInteractions(journal);
    }
}
