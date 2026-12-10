package ua.khai.library.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ua.khai.library.api.Book;
import ua.khai.library.api.Reader;

/** Реалізація інтерфейсу Reader. */
public class SimpleReader implements Reader {

    private final String id;
    private final String name;
    private final String address;
    private final String contact;
    private final List<Book> borrowed = new ArrayList<>();

    public SimpleReader(String id, String name, String address, String contact) {
        this.id = SimpleBook.requireText(id, "номер квитка");
        this.name = SimpleBook.requireText(name, "ім'я");
        this.address = address == null ? "" : address.trim();
        this.contact = contact == null ? "" : contact.trim();
    }

    @Override public String getId() { return id; }
    @Override public String getName() { return name; }
    @Override public String getAddress() { return address; }
    @Override public String getContact() { return contact; }

    @Override
    public List<Book> getBorrowedBooks() {
        return Collections.unmodifiableList(borrowed);
    }

    @Override
    public void addBorrowedBook(Book book) {
        borrowed.add(book);
    }

    @Override
    public boolean removeBorrowedBook(Book book) {
        return borrowed.remove(book);
    }

    @Override
    public String toString() {
        return String.format("%s | %s | книг на руках: %d", id, name, borrowed.size());
    }
}
