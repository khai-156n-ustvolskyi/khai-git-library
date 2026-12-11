package ua.khai.library.storage;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ua.khai.library.api.Book;
import ua.khai.library.api.CatalogStorage;
import ua.khai.library.api.LibraryException;
import ua.khai.library.api.LibraryManagementSystem;
import ua.khai.library.api.Reader;
import ua.khai.library.api.StorageException;
import ua.khai.library.core.InMemoryLibrary;
import ua.khai.library.core.Loan;
import ua.khai.library.core.LoanJournal;
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;

/**
 * Зберігає каталог у два файли CSV (UTF-8) у заданому каталозі:
 * {@code readers.csv} — читачі, {@code books.csv} — книги і номер читача, у якого книга на руках.
 * Якщо сховищу передано журнал видач, він зберігається у {@code loans.csv} (ФВ-9, #29).
 */
public class CsvCatalogStorage implements CatalogStorage {

    static final String READERS = "readers.csv";
    static final String BOOKS = "books.csv";
    static final String LOANS = "loans.csv";
    private static final String READERS_HEADER = "id;name;address;contact";
    private static final String BOOKS_HEADER = "isbn;title;author;year;reader";
    private static final String LOANS_HEADER = "isbn;reader;issued;due;returned";

    private final Path dir;
    private final LoanJournal journal;

    /** Сховище без журналу видач: лише читачі й книги. */
    public CsvCatalogStorage(Path dir) {
        this(dir, null);
    }

    /** Сховище, що зберігає й відновлює також журнал видач. */
    public CsvCatalogStorage(Path dir, LoanJournal journal) {
        this.dir = Objects.requireNonNull(dir, "каталог");
        this.journal = journal;
    }

    /**
     * Тестові набори даних: порожня система; книги й читачі з {@code ;} і лапками в полях; видана книга;
     * сховище з журналом і без нього (є чи немає {@code loans.csv}); каталог, який не можна створити.
     * У тестах консолі це сховище замінює макет {@code CatalogStorage}.
     */
    @Override
    public void save(LibraryManagementSystem library) {
        Map<String, String> holder = new HashMap<>();
        List<String> readers = new ArrayList<>();
        readers.add(READERS_HEADER);
        for (Reader r : library.getAllReaders()) {
            readers.add(Csv.join(r.getId(), r.getName(), r.getAddress(), r.getContact()));
            for (Book b : r.getBorrowedBooks()) {
                holder.put(b.getIsbn(), r.getId());
            }
        }
        List<String> books = new ArrayList<>();
        books.add(BOOKS_HEADER);
        for (Book b : library.getAllBooks()) {
            books.add(Csv.join(b.getIsbn(), b.getTitle(), b.getAuthor(),
                    String.valueOf(b.getYear()), holder.getOrDefault(b.getIsbn(), "")));
        }
        try {
            Files.createDirectories(dir);
            Files.write(dir.resolve(READERS), readers, UTF_8);
            Files.write(dir.resolve(BOOKS), books, UTF_8);
            if (journal != null) {
                List<String> loans = new ArrayList<>();
                loans.add(LOANS_HEADER);
                for (Loan l : journal.all()) {
                    loans.add(Csv.join(l.isbn(), l.readerId(), l.issued().toString(), l.due().toString(),
                            l.returned() == null ? "" : l.returned().toString()));
                }
                Files.write(dir.resolve(LOANS), loans, UTF_8);
            }
        } catch (IOException e) {
            throw new StorageException("Не вдалося зберегти каталог у " + dir + ": " + e.getMessage(), e);
        }
    }

    /**
     * Тестові набори даних: збережений раніше каталог; непорожня система; відсутній файл; рядок з неправильною
     * кількістю полів; рік поза межами; файл не в UTF-8; каталог без {@code loans.csv}; некоректна дата в {@code loans.csv}.
     */
    @Override
    public void load(LibraryManagementSystem library) {
        if (!library.getAllBooks().isEmpty() || !library.getAllReaders().isEmpty()) {
            throw new StorageException("Каталог можна завантажити лише в порожню систему");
        }
        List<String[]> readers = read(READERS, 4);
        List<String[]> books = read(BOOKS, 5);
        // Спершу перевіряємо весь каталог у тимчасовій системі: якщо файл пошкоджено,
        // цільова система лишається порожньою (ФВ-7, дефект #12).
        // Журнал читається до заповнення системи: пошкоджений loans.csv теж не змінює її.
        // Каталог без loans.csv (збережений до М5) завантажується, видачі отримують сьогоднішню дату.
        List<Loan> loans = journal != null && Files.isRegularFile(dir.resolve(LOANS)) ? loans() : null;
        fill(new InMemoryLibrary(), readers, books);
        fill(library, readers, books);
        if (loans != null) {
            journal.restore(loans);
        }
    }

    private List<Loan> loans() {
        List<Loan> out = new ArrayList<>();
        for (String[] f : read(LOANS, 5)) {
            out.add(new Loan(f[0], f[1], date(f[2]), date(f[3]), f[4].isEmpty() ? null : date(f[4])));
        }
        return out;
    }

    private static LocalDate date(String s) {
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            throw new StorageException(LOANS + ": некоректна дата " + s, e);
        }
    }

    private static void fill(LibraryManagementSystem library, List<String[]> readers, List<String[]> books) {
        try {
            for (String[] r : readers) {
                library.registerReader(new SimpleReader(r[0], r[1], r[2], r[3]));
            }
            for (String[] b : books) {
                library.addBook(new SimpleBook(b[0], b[1], b[2], year(b[3])));
            }
            for (String[] b : books) {
                if (!b[4].isEmpty()) {
                    library.issueBook(b[0], b[4]);
                }
            }
        } catch (StorageException e) {
            throw e;
        } catch (LibraryException | IllegalArgumentException e) {
            throw new StorageException("Пошкоджений каталог: " + e.getMessage(), e);
        }
    }

    private List<String[]> read(String name, int fields) {
        Path file = dir.resolve(name);
        if (!Files.isRegularFile(file)) {
            throw new StorageException("Файл не знайдено: " + file);
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, UTF_8);
        } catch (CharacterCodingException e) {   // напр. CSV, збережений в Excel у кодуванні Windows-1251
            throw new StorageException("Файл " + file + " не в кодуванні UTF-8: збережіть його як «CSV UTF-8»", e);
        } catch (IOException e) {
            throw new StorageException("Не вдалося прочитати " + file + ": " + e.getMessage(), e);
        }
        List<String[]> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {   // рядок 0 — заголовок
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            String[] f = Csv.split(line);
            if (f == null || f.length != fields) {
                throw new StorageException(name + ", рядок " + (i + 1) + ": очікується полів — " + fields);
            }
            rows.add(f);
        }
        return rows;
    }

    private static int year(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            throw new StorageException("Некоректний рік видання: " + s, e);
        }
    }
}
