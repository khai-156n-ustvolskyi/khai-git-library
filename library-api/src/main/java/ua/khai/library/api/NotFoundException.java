package ua.khai.library.api;

/** Книгу або читача не знайдено. */
public class NotFoundException extends LibraryException {
    public NotFoundException(String message) {
        super(message);
    }
}
