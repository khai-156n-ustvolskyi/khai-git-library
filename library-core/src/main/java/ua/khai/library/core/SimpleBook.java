package ua.khai.library.core;

import java.util.Objects;

import ua.khai.library.api.Book;

/** Реалізація інтерфейсу Book. Рівність книг визначається лише за ISBN. */
public class SimpleBook implements Book {

    private final String isbn;
    private final String title;
    private final String author;
    private final int year;
    private boolean available = true;

    public SimpleBook(String isbn, String title, String author, int year) {
        this.isbn = requireText(isbn, "ISBN");
        this.title = requireText(title, "назва");
        this.author = requireText(author, "автор");
        if (year < 1450 || year > java.time.Year.now().getValue()) {
            throw new IllegalArgumentException("Некоректний рік видання: " + year);
        }
        this.year = year;
    }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Поле «" + field + "» не може бути порожнім");
        }
        return value.trim();
    }

    @Override public String getIsbn() { return isbn; }
    @Override public String getTitle() { return title; }
    @Override public String getAuthor() { return author; }
    @Override public int getYear() { return year; }
    @Override public boolean isAvailable() { return available; }
    @Override public void setAvailable(boolean available) { this.available = available; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Book other && isbn.equals(other.getIsbn());
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | %d | %s", isbn, title, author, year,
                available ? "доступна" : "видана");
    }
}
