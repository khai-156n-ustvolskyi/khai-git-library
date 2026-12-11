package ua.khai.library.core;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import ua.khai.library.api.Book;
import ua.khai.library.api.BookNotAvailableException;
import ua.khai.library.api.DuplicateException;
import ua.khai.library.api.LibraryException;
import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.api.NotFoundException;
import ua.khai.library.api.Reader;

/** Реалізація системи керування бібліотекою, що зберігає дані в пам'яті. */
public class InMemoryLibrary implements LibraryManagementSystem {

    private final Map<String, Book> books = new LinkedHashMap<>();
    private final Map<String, Reader> readers = new LinkedHashMap<>();
    private final LoanJournal journal;

    /** Система з журналом видач за системним годинником (для тестів, яким дати не важливі). */
    public InMemoryLibrary() {
        this(new LoanJournal(Clock.systemDefaultZone()));
    }

    /** Впровадження через конструктор (ЛП4): журнал видач передає код, що створює систему. */
    public InMemoryLibrary(LoanJournal journal) {
        this.journal = Objects.requireNonNull(journal, "journal");
    }

    /** Журнал видач цієї системи (ФВ-9). */
    public LoanJournal getJournal() {
        return journal;
    }

    @Override
    public void addBook(Book book) {
        if (books.containsKey(book.getIsbn())) {
            throw new DuplicateException("Книга з ISBN " + book.getIsbn() + " уже є в бібліотеці");
        }
        books.put(book.getIsbn(), book);
    }

    @Override
    public void registerReader(Reader reader) {
        if (readers.containsKey(reader.getId())) {
            throw new DuplicateException("Читач з квитком " + reader.getId() + " уже зареєстрований");
        }
        readers.put(reader.getId(), reader);
    }

    /**
     * Тестові набори даних (макет {@code LoanJournal}): видача доступної книги — один виклик {@code open};
     * книга вже видана іншому чи цьому читачу, неіснуючі ISBN або читач — виняток і жодного виклику журналу.
     */
    @Override
    public void issueBook(String isbn, String readerId) {
        Book book = book(isbn);
        Reader reader = reader(readerId);
        if (!book.isAvailable()) {
            if (reader.getBorrowedBooks().contains(book)) {
                throw new BookNotAvailableException("Книга «" + book.getTitle() + "» уже є у читача " + reader.getName());
            }
            throw new BookNotAvailableException("Книгу «" + book.getTitle() + "» уже видано іншому читачу");
        }
        book.setAvailable(false);
        reader.addBorrowedBook(book);
        journal.open(isbn, readerId);
    }

    /**
     * Тестові набори даних (макет {@code LoanJournal}): повернення читачем, який брав книгу, — один виклик
     * {@code close}; повернення читачем, який книги не брав, — {@code LibraryException} без виклику журналу.
     */
    @Override
    public void returnBook(String isbn, String readerId) {
        Book book = book(isbn);
        Reader reader = reader(readerId);
        if (!reader.removeBorrowedBook(book)) {
            throw new LibraryException("Читач " + reader.getName() + " не брав книгу «" + book.getTitle() + "»");
        }
        book.setAvailable(true);
        journal.close(isbn, readerId);
    }

    @Override
    public void removeBook(String isbn) {
        Book book = book(isbn);
        if (!book.isAvailable()) {
            throw new BookNotAvailableException("Книгу «" + book.getTitle() + "» не можна списати: вона на руках у читача");
        }
        books.remove(isbn);
    }

    @Override
    public void removeReader(String readerId) {
        Reader reader = reader(readerId);
        if (!reader.getBorrowedBooks().isEmpty()) {
            throw new LibraryException("Читача " + reader.getName() + " не можна вилучити: книг на руках — "
                    + reader.getBorrowedBooks().size());
        }
        readers.remove(readerId);
    }

    @Override
    public List<Book> findByTitle(String text) {
        String q = text.toLowerCase(Locale.ROOT);
        return filter(b -> b.getTitle().toLowerCase(Locale.ROOT).contains(q));
    }

    @Override
    public List<Book> findByAuthor(String text) {
        String q = text.toLowerCase(Locale.ROOT);
        return filter(b -> b.getAuthor().toLowerCase(Locale.ROOT).contains(q));
    }

    @Override
    public List<Book> findByYear(int year) {
        return filter(b -> b.getYear() == year);
    }

    @Override
    public List<Book> findAvailable() {
        return filter(Book::isAvailable);
    }

    @Override
    public List<Book> getAllBooks() {
        return List.copyOf(books.values());
    }

    @Override
    public List<Reader> getAllReaders() {
        return List.copyOf(readers.values());
    }

    private List<Book> filter(Predicate<Book> p) {
        List<Book> out = new ArrayList<>();
        for (Book b : books.values()) {
            if (p.test(b)) {
                out.add(b);
            }
        }
        return out;
    }

    private Book book(String isbn) {
        Book b = books.get(isbn);
        if (b == null) {
            throw new NotFoundException("Книгу з ISBN " + isbn + " не знайдено");
        }
        return b;
    }

    private Reader reader(String id) {
        Reader r = readers.get(id);
        if (r == null) {
            throw new NotFoundException("Читача з квитком " + id + " не знайдено");
        }
        return r;
    }
}
