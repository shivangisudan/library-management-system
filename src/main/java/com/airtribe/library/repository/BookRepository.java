package com.airtribe.library.repository;

import com.airtribe.library.model.Book;
import com.airtribe.library.model.BookCopy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory store for titles and their physical copies.
 *
 * <p>The brief explicitly leaves persistence out of scope, so this is a plain
 * collection-backed repository. It is deliberately the only place that knows
 * how books and copies are kept, so a database-backed implementation could
 * replace it later without touching the services.</p>
 *
 * <p>Not thread-safe: the CLI is single threaded and each test builds its own
 * instance.</p>
 */
public class BookRepository {

    private final Map<String, Book> booksByIsbn = new LinkedHashMap<>();
    private final Map<String, BookCopy> copiesById = new LinkedHashMap<>();

    public Book save(Book book) {
        booksByIsbn.put(book.getIsbn(), book);
        return book;
    }

    public Optional<Book> findByIsbn(String isbn) {
        return Optional.ofNullable(booksByIsbn.get(isbn));
    }

    public boolean existsByIsbn(String isbn) {
        return booksByIsbn.containsKey(isbn);
    }

    public List<Book> findAll() {
        return List.copyOf(booksByIsbn.values());
    }

    /** Removes a title together with every copy of it. */
    public void delete(String isbn) {
        booksByIsbn.remove(isbn);
        copiesById.values().removeIf(copy -> copy.getBook().getIsbn().equals(isbn));
    }

    public BookCopy saveCopy(BookCopy copy) {
        copiesById.put(copy.getCopyId(), copy);
        return copy;
    }

    public Optional<BookCopy> findCopy(String copyId) {
        return Optional.ofNullable(copiesById.get(copyId));
    }

    public List<BookCopy> copiesOf(String isbn) {
        return copiesById.values().stream()
                .filter(copy -> copy.getBook().getIsbn().equals(isbn))
                .toList();
    }

    public List<BookCopy> copiesOf(String isbn, String branchId) {
        return copiesOf(isbn).stream()
                .filter(copy -> copy.getBranchId().equals(branchId))
                .toList();
    }

    public List<BookCopy> availableCopiesOf(String isbn) {
        return copiesOf(isbn).stream().filter(BookCopy::isAvailable).toList();
    }

    public List<BookCopy> availableCopiesOf(String isbn, String branchId) {
        return copiesOf(isbn, branchId).stream().filter(BookCopy::isAvailable).toList();
    }

    public List<BookCopy> allCopies() {
        return List.copyOf(copiesById.values());
    }

    public List<BookCopy> copiesInBranch(String branchId) {
        List<BookCopy> result = new ArrayList<>();
        for (BookCopy copy : copiesById.values()) {
            if (copy.getBranchId().equals(branchId)) {
                result.add(copy);
            }
        }
        return result;
    }

    public int availableCount(String isbn) {
        return availableCopiesOf(isbn).size();
    }

    public int borrowedCount(String isbn) {
        return (int) copiesOf(isbn).stream().filter(copy -> !copy.isAvailable()).count();
    }

    public int totalCopies() {
        return copiesById.size();
    }

    Collection<Book> allBooksView() {
        return booksByIsbn.values();
    }
}
