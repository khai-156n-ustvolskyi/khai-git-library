package ua.khai.library.api;

/** Повідомлення не надіслано: канал недоступний або контакт не приймає повідомлень. */
public class NotificationException extends LibraryException {

    public NotificationException(String message) {
        super(message);
    }

    public NotificationException(String message, Throwable cause) {
        super(message, cause);
    }
}
