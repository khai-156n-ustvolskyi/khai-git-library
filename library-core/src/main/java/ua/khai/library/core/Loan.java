package ua.khai.library.core;

import java.time.LocalDate;

/**
 * Запис журналу видач (ФВ-9).
 * @param returned дата повернення; {@code null} — книга ще на руках
 */
public record Loan(String isbn, String readerId, LocalDate issued, LocalDate due, LocalDate returned) {

    /** Книга ще не повернута. */
    public boolean isOpen() {
        return returned == null;
    }

    /** Прострочена на дату {@code on}: не повернута, а термін повернення минув. */
    public boolean isOverdueOn(LocalDate on) {
        return isOpen() && on.isAfter(due);
    }

    /** Цей самий запис із датою повернення. */
    Loan closedOn(LocalDate date) {
        return new Loan(isbn, readerId, issued, due, date);
    }
}
