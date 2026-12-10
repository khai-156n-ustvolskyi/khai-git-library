package ua.khai.library.api;

/**
 * Сховище каталогу: зберігає фонд, читачів і стан видачі між запусками (ФВ-7).
 * Працює лише через інтерфейс {@link LibraryManagementSystem}, тому не залежить від реалізації системи.
 */
public interface CatalogStorage {

    /**
     * Зберігає всі книги, усіх читачів і те, які книги в кого на руках.
     * @throws StorageException якщо записати дані не вдалося
     */
    void save(LibraryManagementSystem library);

    /**
     * Завантажує збережений стан у порожню систему.
     * @throws StorageException якщо система не порожня, файлів немає або вони пошкоджені
     */
    void load(LibraryManagementSystem library);
}
