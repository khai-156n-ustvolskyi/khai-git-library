package ua.khai.library.core;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;

/** Звіти за журналом видач (ФВ-10). Журнал отримує через конструктор. */
public class LoanReport {

    /** Рядок звіту: ключ (ISBN або номер квитка) і кількість видач. */
    public record Count(String key, long count) {
    }

    private final LoanJournal journal;

    public LoanReport(LoanJournal journal) {
        this.journal = Objects.requireNonNull(journal, "journal");
    }

    /**
     * Кількість видач кожної книги за весь журнал: від найчастіше виданої, за рівної кількості — за ISBN.
     * <p>Тестові набори даних (макет {@code LoanJournal}): порожній журнал; книги з різною і з однаковою кількістю видач.
     */
    public List<Count> issuesPerBook() {
        return count(journal.all(), Loan::isbn);
    }

    /**
     * Найактивніші читачі: кількість видач із датою видачі в межах [from, to] включно.
     * <p>Тестові набори даних (макет {@code LoanJournal}): період на весь місяць, вужчий за місяць,
     * з одного дня (межі включно), поза всіма видачами; {@code limit} менший і більший за кількість читачів;
     * помилкові: {@code from} пізніше за {@code to}, {@code limit} 0.
     * @param limit скільки читачів показати
     * @throws IllegalArgumentException якщо from пізніше за to або limit менше 1
     */
    public List<Count> topReaders(LocalDate from, LocalDate to, int limit) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Початок періоду пізніше за кінець: " + from + " > " + to);
        }
        if (limit < 1) {
            throw new IllegalArgumentException("Кількість читачів має бути не менше 1: " + limit);
        }
        List<Loan> inPeriod = new ArrayList<>();
        for (Loan l : journal.all()) {
            if (!l.issued().isBefore(from) && !l.issued().isAfter(to)) {
                inPeriod.add(l);
            }
        }
        List<Count> all = count(inPeriod, Loan::readerId);
        return List.copyOf(all.subList(0, Math.min(limit, all.size())));
    }

    private static List<Count> count(List<Loan> loans, Function<Loan, String> key) {
        Map<String, Long> counts = new TreeMap<>();
        for (Loan l : loans) {
            counts.merge(key.apply(l), 1L, Long::sum);
        }
        List<Count> out = new ArrayList<>();
        counts.forEach((k, n) -> out.add(new Count(k, n)));
        out.sort(Comparator.comparingLong(Count::count).reversed().thenComparing(Count::key));
        return out;
    }
}
