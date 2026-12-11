package ua.khai.library.api;

import java.util.List;

/**
 * Система керування бібліотекою: фонд, читачі, видача й повернення книг, пошук.
 */
public interface LibraryManagementSystem {

    /** Додає книгу до фонду. @throws DuplicateException якщо книга з таким ISBN уже є */
    void addBook(Book book);

    /** Реєструє читача. @throws DuplicateException якщо читач з таким номером уже є */
    void registerReader(Reader reader);

    /**
     * Видає книгу читачу.
     * @throws NotFoundException якщо книгу або читача не знайдено
     * @throws BookNotAvailableException якщо книгу вже взяв інший читач
     */
    void issueBook(String isbn, String readerId);

    /**
     * Приймає книгу від читача.
     * @throws NotFoundException якщо книгу або читача не знайдено
     * @throws LibraryException якщо цей читач цієї книги не брав
     */
    void returnBook(String isbn, String readerId);

    /**
     * Списує книгу з фонду (ФВ-8).
     * @throws NotFoundException якщо книгу не знайдено
     * @throws BookNotAvailableException якщо книга зараз на руках у читача
     */
    default void removeBook(String isbn) {
        throw new UnsupportedOperationException("ФВ-8: списання книг ще не реалізовано");
    }

    /**
     * Вилучає читача (ФВ-8).
     * @throws NotFoundException якщо читача не знайдено
     * @throws LibraryException якщо в читача є книги на руках
     */
    default void removeReader(String readerId) {
        throw new UnsupportedOperationException("ФВ-8: вилучення читачів ще не реалізовано");
    }

    /** Пошук за частиною назви (без урахування регістру). */
    List<Book> findByTitle(String text);

    /** Пошук за частиною імені автора (без урахування регістру). */
    List<Book> findByAuthor(String text);

    /** Пошук за роком видання. */
    List<Book> findByYear(int year);

    /** Книги, доступні для видачі. */
    List<Book> findAvailable();

    /** Усі книги фонду. */
    List<Book> getAllBooks();

    /** Усі зареєстровані читачі. */
    List<Reader> getAllReaders();
}
