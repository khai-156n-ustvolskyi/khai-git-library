package ua.khai.library.storage;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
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
import ua.khai.library.core.SimpleBook;
import ua.khai.library.core.SimpleReader;

/**
 * Зберігає каталог у два файли CSV (UTF-8) у заданому каталозі:
 * {@code readers.csv} — читачі, {@code books.csv} — книги і номер читача, у якого книга на руках.
 */
public class CsvCatalogStorage implements CatalogStorage {

    static final String READERS = "readers.csv";
    static final String BOOKS = "books.csv";
    private static final String READERS_HEADER = "id;name;address;contact";
    private static final String BOOKS_HEADER = "isbn;title;author;year;reader";

    private final Path dir;

    public CsvCatalogStorage(Path dir) {
        this.dir = Objects.requireNonNull(dir, "каталог");
    }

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
        } catch (IOException e) {
            throw new StorageException("Не вдалося зберегти каталог у " + dir + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void load(LibraryManagementSystem library) {
        if (!library.getAllBooks().isEmpty() || !library.getAllReaders().isEmpty()) {
            throw new StorageException("Каталог можна завантажити лише в порожню систему");
        }
        List<String[]> readers = read(READERS, 4);
        List<String[]> books = read(BOOKS, 5);
        // Спершу перевіряємо весь каталог у тимчасовій системі: якщо файл пошкоджено,
        // цільова система лишається порожньою (ФВ-7, дефект #12).
        fill(new InMemoryLibrary(), readers, books);
        fill(library, readers, books);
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
