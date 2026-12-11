package ua.khai.library.app;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Function;

import ua.khai.library.api.Book;
import ua.khai.library.api.CatalogStorage;
import ua.khai.library.api.LibraryException;
import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.core.Loan;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.LoanReport;
import ua.khai.library.core.ReminderService;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;
import ua.khai.library.storage.CsvCatalogStorage;

/**
 * Консольний інтерфейс бібліотекаря. Команди читаються по рядку, поля розділяються «;».
 * Залежності отримує через конструктор (ЛП4); створюються вони лише в {@link #main}.
 */
public class Main {

    static final String HELP = """
            Команди (поля через «;»):
              book ISBN;назва;автор;рік         додати книгу
              reader номер;ім'я;адреса;контакт  зареєструвати читача
              issue ISBN;номер                  видати книгу
              return ISBN;номер                 повернути книгу
              find title|author|year;текст      пошук
              remove-book ISBN                  списати книгу (не на руках)
              remove-reader номер               вилучити читача (без книг)
              loans                             журнал видач
              overdue [РРРР-ММ-ДД]              прострочені видачі на сьогодні або на дату
              report-books                      кількість видач кожної книги
              report-readers від;до[;N]         N найактивніших читачів за період (типово 5)
              remind [РРРР-ММ-ДД]               нагадування читачам із простроченими книгами
              books | available | readers       списки
              save каталог | load каталог       зберегти / завантажити каталог (CSV)
              help | exit""";

    private final LibraryManagementSystem library;
    private final LoanJournal journal;
    private final LoanReport reports;
    private final ReminderService reminders;
    private final Function<Path, ? extends CatalogStorage> storages;
    private final PrintStream out;

    /**
     * @param library система, з якою працює консоль
     * @param journal журнал видач цієї системи
     * @param reports звіти за цим журналом
     * @param reminders нагадування читачам (ФВ-11)
     * @param storages фабрика сховища: каталог, вказаний у команді save/load, → сховище цього каталогу
     * @param out куди виводити відповіді
     */
    Main(LibraryManagementSystem library, LoanJournal journal, LoanReport reports, ReminderService reminders,
            Function<Path, ? extends CatalogStorage> storages, PrintStream out) {
        this.library = library;
        this.journal = journal;
        this.reports = reports;
        this.reminders = reminders;
        this.storages = storages;
        this.out = out;
    }

    public static void main(String[] args) throws Exception {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        LoanJournal journal = new LoanJournal(clock(System.getProperty("library.today")));
        InMemoryLibrary library = new InMemoryLibrary(journal);
        ReminderService reminders = new ReminderService(library, journal, new ConsoleChannel(out));
        Main app = new Main(library, journal, new LoanReport(journal), reminders,
                dir -> new CsvCatalogStorage(dir, journal), out);
        out.println("Система керування бібліотекою. help — список команд.");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        while ((line = in.readLine()) != null) {
            out.println("> " + line);
            if (!app.execute(line.trim())) {
                break;
            }
        }
    }

    /**
     * Виконує одну команду; повертає false для exit.
     * <p>Тестові набори даних (макети: фабрика сховища, {@code CatalogStorage}, {@code ReminderService}):
     * {@code save}/{@code load} з каталогом — фабрика отримує саме цей шлях; помилка сховища — повідомлення
     * «Помилка: …» і консоль працює далі; {@code remind} без дати (сьогодні) і з датою; дата в неправильному форматі;
     * недостатньо полів; невідома команда.
     */
    boolean execute(String line) {
        if (line.isEmpty()) {
            return true;
        }
        int sp = line.indexOf(' ');
        String cmd = sp < 0 ? line : line.substring(0, sp);
        String[] f = sp < 0 ? new String[0] : line.substring(sp + 1).split("\\s*;\\s*");
        try {
            switch (cmd) {
                case "book" -> {
                    need(f, 4);
                    library.addBook(new SimpleBook(f[0], f[1], f[2], year(f[3])));
                    out.println("Книгу додано");
                }
                case "reader" -> {
                    need(f, 2);
                    library.registerReader(new SimpleReader(f[0], f[1],
                            f.length > 2 ? f[2] : "", f.length > 3 ? f[3] : ""));
                    out.println("Читача зареєстровано");
                }
                case "issue" -> {
                    need(f, 2);
                    library.issueBook(f[0], f[1]);
                    out.println("Книгу видано");
                }
                case "return" -> {
                    need(f, 2);
                    library.returnBook(f[0], f[1]);
                    out.println("Книгу повернуто");
                }
                case "find" -> {
                    need(f, 2);
                    print(switch (f[0]) {
                        case "title" -> library.findByTitle(f[1]);
                        case "author" -> library.findByAuthor(f[1]);
                        case "year" -> library.findByYear(year(f[1]));
                        default -> throw new IllegalArgumentException("Критерій пошуку: title, author або year");
                    });
                }
                case "remove-book" -> {
                    need(f, 1);
                    library.removeBook(f[0]);
                    out.println("Книгу списано");
                }
                case "remove-reader" -> {
                    need(f, 1);
                    library.removeReader(f[0]);
                    out.println("Читача вилучено");
                }
                case "loans" -> printLoans(journal.all(), null);
                case "overdue" -> {
                    LocalDate on = f.length > 0 ? date(f[0]) : journal.today();
                    out.println("Прострочені видачі на " + on + ":");
                    printLoans(journal.overdueOn(on), on);
                }
                case "report-books" -> {
                    out.println("Видачі за книгами:");
                    printCounts(reports.issuesPerBook(), isbn -> library.getAllBooks().stream()
                            .filter(b -> b.getIsbn().equals(isbn)).map(Book::getTitle).findFirst().orElse("(списана)"));
                }
                case "report-readers" -> {
                    need(f, 2);
                    LocalDate from = date(f[0]);
                    LocalDate to = date(f[1]);
                    int limit = f.length > 2 ? count(f[2]) : 5;
                    List<LoanReport.Count> top = reports.topReaders(from, to, limit);
                    out.println("Найактивніші читачі за " + from + " — " + to + ":");
                    printCounts(top, id -> library.getAllReaders().stream()
                            .filter(r -> r.getId().equals(id)).map(r -> r.getName()).findFirst().orElse("(вилучений)"));
                }
                case "remind" -> {
                    LocalDate on = f.length > 0 ? date(f[0]) : journal.today();
                    out.println("Нагадування за видачами, простроченими на " + on + ":");
                    ReminderService.Result r = reminders.remind(on);
                    out.println("Надіслано: " + r.sent() + ", без контакту: " + r.skipped() + ", помилок: " + r.failed());
                }
                case "books" -> print(library.getAllBooks());
                case "available" -> print(library.findAvailable());
                case "readers" -> library.getAllReaders().forEach(r -> out.println("  " + r));
                case "save" -> {
                    need(f, 1);
                    storages.apply(Path.of(f[0])).save(library);
                    out.println("Каталог збережено: " + f[0]);
                }
                case "load" -> {
                    need(f, 1);
                    storages.apply(Path.of(f[0])).load(library);
                    out.println("Каталог завантажено: книг — " + library.getAllBooks().size()
                            + ", читачів — " + library.getAllReaders().size());
                }
                case "help" -> out.println(HELP);
                case "exit" -> {
                    return false;
                }
                default -> out.println("Невідома команда: " + cmd + " (help — список команд)");
            }
        } catch (LibraryException | IllegalArgumentException e) {
            out.println("Помилка: " + e.getMessage());
        }
        return true;
    }

    private void print(List<Book> list) {
        if (list.isEmpty()) {
            out.println("  (нічого не знайдено)");
        }
        list.forEach(b -> out.println("  " + b));
    }

    /** Рядки звіту: ключ, назва (книги або читача) і кількість видач. */
    private void printCounts(List<LoanReport.Count> counts, Function<String, String> name) {
        if (counts.isEmpty()) {
            out.println("  (нічого не знайдено)");
        }
        counts.forEach(c -> out.println("  " + c.key() + " | " + name.apply(c.key()) + " | видач: " + c.count()));
    }

    private static int count(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Кількість читачів має бути цілим числом: " + s);
        }
    }

    /** Журнал видач; якщо задано дату, показує, на скільки днів прострочено. */
    private void printLoans(List<Loan> loans, LocalDate on) {
        if (loans.isEmpty()) {
            out.println("  (нічого не знайдено)");
        }
        for (Loan l : loans) {
            String state = on != null ? "прострочено днів: " + (on.toEpochDay() - l.due().toEpochDay())
                    : l.isOpen() ? "на руках" : "повернуто " + l.returned();
            out.println("  " + l.isbn() + " | " + l.readerId() + " | видано " + l.issued()
                    + " | термін " + l.due() + " | " + state);
        }
    }

    /**
     * Годинник для журналу видач. Властивість {@code library.today=РРРР-ММ-ДД} фіксує дату —
     * для ручної перевірки термінів; без неї — системний годинник.
     */
    static Clock clock(String today) {
        ZoneId zone = ZoneId.systemDefault();
        return today == null ? Clock.system(zone)
                : Clock.fixed(LocalDate.parse(today).atStartOfDay(zone).toInstant(), zone);
    }

    private static LocalDate date(String s) {
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Дата має бути у форматі РРРР-ММ-ДД: " + s);
        }
    }

    /** Рік з рядка; нечислове значення — зрозуміле повідомлення замість «For input string» (ФВ-12). */
    private static int year(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Рік має бути цілим числом: " + s);
        }
    }

    private static void need(String[] f, int n) {
        if (f.length < n) {
            throw new IllegalArgumentException("Недостатньо полів (потрібно " + n + "), див. help");
        }
    }
}
