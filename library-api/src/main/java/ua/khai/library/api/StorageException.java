package ua.khai.library.api;

/** Помилка збереження або завантаження каталогу. */
public class StorageException extends LibraryException {
    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
