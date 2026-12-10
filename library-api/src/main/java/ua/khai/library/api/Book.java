package ua.khai.library.api;

/**
 * Книга бібліотечного фонду.
 * Ідентифікується за ISBN; статус доступності змінює лише система керування бібліотекою.
 */
public interface Book {

    /** Унікальний ідентифікатор книги (ISBN). */
    String getIsbn();

    /** Назва книги. */
    String getTitle();

    /** Автор (або автори через кому). */
    String getAuthor();

    /** Рік видання. */
    int getYear();

    /** true, якщо книга є на полиці й її можна видати. */
    boolean isAvailable();

    /** Змінює статус доступності (викликає система керування бібліотекою). */
    void setAvailable(boolean available);
}
