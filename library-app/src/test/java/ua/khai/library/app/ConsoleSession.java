package ua.khai.library.app;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Клас-обгортка для тестів консолі (тестувальник): виконує команди через {@link Main#execute}
 * і повертає весь вивід одним рядком, як його побачив би бібліотекар.
 */
final class ConsoleSession {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

    /** Потік виводу, який треба передати в конструктор Main. */
    PrintStream out() {
        return out;
    }

    /** Виконує команди по черзі й повертає вивід, накопичений за цей виклик. */
    String run(Main main, String... commands) {
        buffer.reset();
        for (String c : commands) {
            main.execute(c);
        }
        return buffer.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
