package ua.khai.library.api;

/**
 * Канал повідомлень для нагадувань читачам (ФВ-11): e-mail, SMS тощо.
 * Система залежить лише від цього інтерфейсу, конкретний канал передається через конструктор.
 */
public interface NotificationChannel {

    /**
     * Надсилає повідомлення на контакт читача.
     * @throws NotificationException якщо повідомлення не вдалося надіслати
     */
    void send(String contact, String message);
}
