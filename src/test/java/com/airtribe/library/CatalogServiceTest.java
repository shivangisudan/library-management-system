package com.airtribe.library;

import com.airtribe.library.exception.BookNotAvailableException;
import com.airtribe.library.exception.BookNotFoundException;
import com.airtribe.library.exception.DuplicateIsbnException;
import com.airtribe.library.exception.InvalidOperationException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Branch;
import com.airtribe.library.search.AuthorSearchStrategy;
import com.airtribe.library.search.CompositeSearchStrategy;
import com.airtribe.library.search.IsbnSearchStrategy;
import com.airtribe.library.search.TitleSearchStrategy;
import com.airtribe.library.support.TestLibrary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Catalog: books, copies, search and transfers")
class CatalogServiceTest {

    private TestLibrary library;
    private Branch central;

    @BeforeEach
    void setUp() {
        library = new TestLibrary();
        central = library.addBranch("Central");
    }

    @Test
    @DisplayName("cataloguing a book creates the requested number of copies")
    void addBookCreatesCopies() {
        Book book = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId(), 3);

        assertEquals(3, library.catalog.copiesOf(book.getIsbn()).size());
        assertEquals(3, library.catalog.availableCount(book.getIsbn()));
        assertEquals(0, library.catalog.borrowedCount(book.getIsbn()));
    }

    @Test
    @DisplayName("the same ISBN cannot be catalogued twice")
    void duplicateIsbnIsRejected() {
        library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008, "Software Engineering",
                central.getBranchId());

        assertThrows(DuplicateIsbnException.class, () -> library.addBook("978-1", "Clean Code (2nd ed)",
                "Robert C. Martin", 2008, "Software Engineering", central.getBranchId()));
    }

    @Test
    @DisplayName("a book cannot be catalogued into an unknown branch")
    void unknownBranchIsRejected() {
        assertThrows(RuntimeException.class, () -> library.addBook("978-1", "Clean Code",
                "Robert C. Martin", 2008, "Software Engineering", "branch-999"));
    }

    @Test
    @DisplayName("adding a copy increases the inventory of that title")
    void addCopyIncreasesInventory() {
        Book book = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId());

        BookCopy copy = library.catalog.addCopy(book.getIsbn(), central.getBranchId());

        assertEquals(2, library.catalog.copiesOf(book.getIsbn()).size());
        assertTrue(copy.isAvailable());
    }

    @Test
    @DisplayName("removing a book removes its copies too")
    void removeBookRemovesCopies() {
        Book book = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId(), 2);

        library.catalog.removeBook(book.getIsbn());

        assertThrows(BookNotFoundException.class, () -> library.catalog.getBook(book.getIsbn()));
        assertTrue(library.books().allCopies().isEmpty());
    }

    @Test
    @DisplayName("updating a book changes the record and every copy sees the new title")
    void updateBookPropagatesToCopies() {
        Book book = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId());

        Book updated = library.catalog.updateBook(book.getIsbn(), "Clean Code, 2nd edition",
                null, 2011, "Software Craft");

        assertEquals("Clean Code, 2nd edition", updated.getTitle());
        assertEquals(2011, updated.getPublicationYear());
        assertEquals("Software Craft", updated.getGenre());
        assertEquals("Clean Code, 2nd edition",
                library.catalog.copiesOf(book.getIsbn()).get(0).getBook().getTitle());
    }

    @Test
    @DisplayName("search by title is a case-insensitive substring match")
    void searchByTitle() {
        library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008, "Software Engineering",
                central.getBranchId());
        library.addBook("978-2", "Refactoring", "Martin Fowler", 2018, "Software Engineering",
                central.getBranchId());

        List<Book> results = library.catalog.search(new TitleSearchStrategy("CLEAN"));

        assertEquals(1, results.size());
        assertEquals("Clean Code", results.get(0).getTitle());
    }

    @Test
    @DisplayName("search by author matches partial names")
    void searchByAuthor() {
        library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008, "Software Engineering",
                central.getBranchId());
        library.addBook("978-2", "Refactoring", "Martin Fowler", 2018, "Software Engineering",
                central.getBranchId());

        List<Book> results = library.catalog.search(new AuthorSearchStrategy("martin"));

        assertEquals(2, results.size());
    }

    @Test
    @DisplayName("search by ISBN ignores hyphens")
    void searchByIsbnIgnoresHyphens() {
        library.addBook("978-0132350884", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId());

        List<Book> results = library.catalog.search(new IsbnSearchStrategy("9780132350884"));

        assertEquals(1, results.size());
        assertEquals("Clean Code", results.get(0).getTitle());
    }

    @Test
    @DisplayName("a composite search requires every condition to match")
    void compositeSearch() {
        library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008, "Software Engineering",
                central.getBranchId());
        library.addBook("978-2", "Refactoring", "Martin Fowler", 2018, "Software Engineering",
                central.getBranchId());

        List<Book> results = library.catalog.search(CompositeSearchStrategy.allOf(
                new TitleSearchStrategy("refactor"), new AuthorSearchStrategy("fowler")));

        assertEquals(1, results.size());
        assertEquals("Refactoring", results.get(0).getTitle());
    }

    @Test
    @DisplayName("a transfer moves available copies to the destination branch")
    void transferMovesCopies() {
        Branch riverside = library.addBranch("Riverside");
        Book book = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId(), 2);

        library.catalog.transfer(book.getIsbn(), central.getBranchId(), riverside.getBranchId(), 1);

        assertEquals(1, library.catalog.availableCopies(book.getIsbn(), central.getBranchId()).size());
        assertEquals(1, library.catalog.availableCopies(book.getIsbn(), riverside.getBranchId()).size());
        assertEquals(2, library.catalog.copiesOf(book.getIsbn()).size());
    }

    @Test
    @DisplayName("a transfer cannot move more copies than are available")
    void transferRejectsTooManyCopies() {
        Branch riverside = library.addBranch("Riverside");
        Book book = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId(), 1);

        assertThrows(BookNotAvailableException.class, () -> library.catalog.transfer(
                book.getIsbn(), central.getBranchId(), riverside.getBranchId(), 2));
    }

    @Test
    @DisplayName("a transfer to the same branch is refused")
    void transferRejectsSameBranch() {
        Book book = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId(), 1);

        assertThrows(InvalidOperationException.class, () -> library.catalog.transfer(
                book.getIsbn(), central.getBranchId(), central.getBranchId(), 1));
    }
}
