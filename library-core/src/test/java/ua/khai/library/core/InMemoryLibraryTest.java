package ua.khai.library.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ua.khai.library.api.BookNotAvailableException;
import ua.khai.library.api.DuplicateException;
import ua.khai.library.api.LibraryException;
import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.api.NotFoundException;

class InMemoryLibraryTest {

    private LibraryManagementSystem lib;
    private SimpleReader ivan;
    private SimpleReader olha;

    @BeforeEach
    void setUp() {
        lib = new InMemoryLibrary();
        lib.addBook(new SimpleBook("978-966-03-1", "Кобзар", "Тарас Шевченко", 1840));
        lib.addBook(new SimpleBook("978-617-12-2", "Тигролови", "Іван Багряний", 1944));
        lib.addBook(new SimpleBook("978-0-13-3", "Clean Code", "Robert Martin", 2008));
        ivan = new SimpleReader("R1", "Іван Петренко", "Харків", "+380000000001");
        olha = new SimpleReader("R2", "Ольга Коваль", "Харків", "olha@example.com");
        lib.registerReader(ivan);
        lib.registerReader(olha);
    }

    @Test
    void addBookRejectsDuplicateIsbn() {
        assertThrows(DuplicateException.class,
                () -> lib.addBook(new SimpleBook("978-966-03-1", "Інша назва", "Інший автор", 2000)));
        assertEquals(3, lib.getAllBooks().size());
    }

    @Test
    void registerReaderRejectsDuplicateId() {
        assertThrows(DuplicateException.class,
                () -> lib.registerReader(new SimpleReader("R1", "Дублікат", "", "")));
    }

    @Test
    void issueMarksBookUnavailableAndAddsToReader() {
        lib.issueBook("978-966-03-1", "R1");
        assertFalse(lib.findByTitle("Кобзар").get(0).isAvailable());
        assertEquals(1, ivan.getBorrowedBooks().size());
        assertEquals(2, lib.findAvailable().size());
    }

    @Test
    void issueOfBorrowedBookToAnotherReaderFails() {
        lib.issueBook("978-966-03-1", "R1");
        assertThrows(BookNotAvailableException.class, () -> lib.issueBook("978-966-03-1", "R2"));
        assertTrue(olha.getBorrowedBooks().isEmpty());
    }

    @Test
    void issueSameBookTwiceToSameReaderFails() {
        lib.issueBook("978-966-03-1", "R1");
        assertThrows(BookNotAvailableException.class, () -> lib.issueBook("978-966-03-1", "R1"));
        assertEquals(1, ivan.getBorrowedBooks().size());
    }

    @Test
    void repeatedIssueToSameReaderSaysBookIsAlreadyWithThisReader() {
        lib.issueBook("978-966-03-1", "R1");
        BookNotAvailableException e = assertThrows(BookNotAvailableException.class,
                () -> lib.issueBook("978-966-03-1", "R1"));
        assertTrue(e.getMessage().contains("уже є у читача Іван Петренко"), e.getMessage());
    }

    @Test
    void returnMakesBookAvailableAgain() {
        lib.issueBook("978-966-03-1", "R1");
        lib.returnBook("978-966-03-1", "R1");
        assertTrue(lib.findByTitle("Кобзар").get(0).isAvailable());
        assertTrue(ivan.getBorrowedBooks().isEmpty());
    }

    @Test
    void returnByWrongReaderFailsAndBookStaysIssued() {
        lib.issueBook("978-966-03-1", "R1");
        assertThrows(LibraryException.class, () -> lib.returnBook("978-966-03-1", "R2"));
        assertFalse(lib.findByTitle("Кобзар").get(0).isAvailable());
    }

    @Test
    void unknownBookOrReaderGivesNotFound() {
        assertThrows(NotFoundException.class, () -> lib.issueBook("000", "R1"));
        assertThrows(NotFoundException.class, () -> lib.issueBook("978-966-03-1", "R99"));
        assertThrows(NotFoundException.class, () -> lib.returnBook("000", "R1"));
    }

    @Test
    void searchByTitleIsCaseInsensitive() {
        assertEquals(1, lib.findByTitle("кобзар").size());
        assertEquals(1, lib.findByTitle("CLEAN").size());
    }

    @Test
    void searchByAuthorFindsPartialName() {
        assertEquals("Тигролови", lib.findByAuthor("багрян").get(0).getTitle());
    }

    @Test
    void searchByYear() {
        assertEquals(1, lib.findByYear(2008).size());
        assertTrue(lib.findByYear(1900).isEmpty());
    }

    @Test
    void listsAreReadOnlySnapshots() {
        assertThrows(UnsupportedOperationException.class, () -> lib.getAllBooks().clear());
        assertThrows(UnsupportedOperationException.class, () -> ivan.getBorrowedBooks().clear());
    }
}
