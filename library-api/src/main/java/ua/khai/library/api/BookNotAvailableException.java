package ua.khai.library.api;

/** Спроба взяти книгу, яку вже видано іншому читачу. */
public class BookNotAvailableException extends LibraryException {
    public BookNotAvailableException(String message) {
        super(message);
    }
}
