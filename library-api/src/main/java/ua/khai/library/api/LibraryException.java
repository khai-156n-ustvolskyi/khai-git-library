package ua.khai.library.api;

/** Базовий виняток бізнес-логіки бібліотеки. */
public class LibraryException extends RuntimeException {
    public LibraryException(String message) {
        super(message);
    }

    public LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}
