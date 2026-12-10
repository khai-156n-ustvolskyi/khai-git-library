package ua.khai.library.api;

/** Спроба додати книгу або читача, які вже є в системі. */
public class DuplicateException extends LibraryException {
    public DuplicateException(String message) {
        super(message);
    }
}
