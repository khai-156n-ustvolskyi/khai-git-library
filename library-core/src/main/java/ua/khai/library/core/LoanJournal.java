package ua.khai.library.core;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Журнал видач (ФВ-9): дата видачі, термін повернення, дата повернення, прострочені видачі.
 * Поточну дату бере з годинника, отриманого через конструктор (ЛП4), тому дати можна перевірити тестом.
 */
public class LoanJournal {

    /** Термін повернення, днів. */
    public static final int LOAN_DAYS = 14;

    private final Clock clock;
    private final List<Loan> loans = new ArrayList<>();

    public LoanJournal(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Поточна дата за годинником журналу. */
    public LocalDate today() {
        return LocalDate.now(clock);
    }

    /** Записує видачу сьогоднішньою датою з терміном повернення через {@value #LOAN_DAYS} днів. */
    public Loan open(String isbn, String readerId) {
        LocalDate d = today();
        Loan loan = new Loan(isbn, readerId, d, d.plusDays(LOAN_DAYS), null);
        loans.add(loan);
        return loan;
    }

    /**
     * Закриває відкриту видачу книги цьому читачу сьогоднішньою датою.
     * @throws IllegalStateException якщо такої відкритої видачі в журналі немає
     */
    public Loan close(String isbn, String readerId) {
        for (int i = loans.size() - 1; i >= 0; i--) {
            Loan l = loans.get(i);
            if (l.isOpen() && l.isbn().equals(isbn) && l.readerId().equals(readerId)) {
                Loan closed = l.closedOn(today());
                loans.set(i, closed);
                return closed;
            }
        }
        throw new IllegalStateException("У журналі немає відкритої видачі книги " + isbn + " читачу " + readerId);
    }

    /** Замінює записи журналу збереженими раніше (завантаження каталогу, #29). */
    public void restore(List<Loan> saved) {
        loans.clear();
        loans.addAll(saved);
    }

    /** Усі записи в порядку видачі. */
    public List<Loan> all() {
        return List.copyOf(loans);
    }

    /** Видачі, прострочені на дату {@code on}. */
    public List<Loan> overdueOn(LocalDate on) {
        List<Loan> out = new ArrayList<>();
        for (Loan l : loans) {
            if (l.isOverdueOn(on)) {
                out.add(l);
            }
        }
        return out;
    }

    /** Видачі, прострочені на сьогодні. */
    public List<Loan> overdue() {
        return overdueOn(today());
    }
}
