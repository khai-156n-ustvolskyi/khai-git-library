package ua.khai.library.api;

import java.util.List;

/**
 * Читач бібліотеки.
 */
public interface Reader {

    /** Номер читацького квитка. */
    String getId();

    /** Ім'я та прізвище. */
    String getName();

    /** Адреса. */
    String getAddress();

    /** Контактна інформація (телефон або e-mail). */
    String getContact();

    /** Незмінний список книг, які зараз на руках у читача. */
    List<Book> getBorrowedBooks();

    /** Додає книгу до списку взятих. */
    void addBorrowedBook(Book book);

    /** Прибирає книгу зі списку взятих; повертає false, якщо такої книги в читача не було. */
    boolean removeBorrowedBook(Book book);
}
