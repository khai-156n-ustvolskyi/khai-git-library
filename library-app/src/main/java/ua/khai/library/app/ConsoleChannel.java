package ua.khai.library.app;

import java.io.PrintStream;

import ua.khai.library.api.NotificationChannel;

/**
 * Канал повідомлень, що виводить нагадування в консоль бібліотекаря. Справжнього шлюзу e-mail чи SMS
 * у проєкті немає; новий канал підключається реалізацією {@link NotificationChannel} у методі {@code Main.main}.
 */
class ConsoleChannel implements NotificationChannel {

    private final PrintStream out;

    ConsoleChannel(PrintStream out) {
        this.out = out;
    }

    @Override
    public void send(String contact, String message) {
        out.println("  → " + contact + ": " + message);
    }
}
