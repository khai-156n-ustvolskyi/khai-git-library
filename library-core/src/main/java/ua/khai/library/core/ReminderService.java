package ua.khai.library.core;

import java.time.LocalDate;
import java.util.Objects;

import ua.khai.library.api.Book;
import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.api.NotificationChannel;
import ua.khai.library.api.NotificationException;
import ua.khai.library.api.Reader;

/**
 * Нагадування читачам із простроченими книгами (ФВ-11). Канал повідомлень, систему і журнал
 * отримує через конструктор, тож у робочій програмі канал можна замінити (e-mail, SMS), а в тесті — макетом.
 */
public class ReminderService {

    /** Підсумок розсилки: надіслано, пропущено (немає контакту), не вдалося надіслати. */
    public record Result(int sent, int skipped, int failed) {
    }

    private final LibraryManagementSystem library;
    private final LoanJournal journal;
    private final NotificationChannel channel;

    public ReminderService(LibraryManagementSystem library, LoanJournal journal, NotificationChannel channel) {
        this.library = Objects.requireNonNull(library, "library");
        this.journal = Objects.requireNonNull(journal, "journal");
        this.channel = Objects.requireNonNull(channel, "channel");
    }

    /**
     * Надсилає по одному нагадуванню на кожну видачу, прострочену на дату {@code on}.
     * Читача без контакту пропускає; збій каналу для одного читача не зупиняє розсилку іншим.
     */
    public Result remind(LocalDate on) {
        int sent = 0;
        int skipped = 0;
        int failed = 0;
        for (Loan loan : journal.overdueOn(on)) {
            Reader reader = reader(loan.readerId());
            if (reader == null || reader.getContact().isBlank()) {
                skipped++;
                continue;
            }
            try {
                channel.send(reader.getContact(),
                        message(reader.getName(), title(loan.isbn()), loan.due(), on.toEpochDay() - loan.due().toEpochDay()));
                sent++;
            } catch (NotificationException e) {
                failed++;
            }
        }
        return new Result(sent, skipped, failed);
    }

    /** Текст нагадування. */
    static String message(String name, String title, LocalDate due, long daysOverdue) {
        return name + ", книгу «" + title + "» треба було повернути до " + due
                + " (прострочено днів: " + daysOverdue + "). Поверніть її, будь ласка, до бібліотеки.";
    }

    private Reader reader(String id) {
        for (Reader r : library.getAllReaders()) {
            if (r.getId().equals(id)) {
                return r;
            }
        }
        return null;
    }

    private String title(String isbn) {
        for (Book b : library.getAllBooks()) {
            if (b.getIsbn().equals(isbn)) {
                return b.getTitle();
            }
        }
        return isbn;
    }
}
