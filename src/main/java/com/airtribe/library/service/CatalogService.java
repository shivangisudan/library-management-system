package com.airtribe.library.service;

import com.airtribe.library.exception.BookNotAvailableException;
import com.airtribe.library.exception.BookNotFoundException;
import com.airtribe.library.exception.BranchNotFoundException;
import com.airtribe.library.exception.DuplicateIsbnException;
import com.airtribe.library.exception.InvalidOperationException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Branch;
import com.airtribe.library.repository.BookRepository;
import com.airtribe.library.repository.BranchRepository;
import com.airtribe.library.repository.LoanRepository;
import com.airtribe.library.search.BookSearchStrategy;
import com.airtribe.library.util.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * Book management: cataloguing titles, keeping the physical copies, searching
 * and moving stock between branches.
 */
public class CatalogService {

    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);

    private final BookRepository books;
    private final BranchRepository branches;
    private final LoanRepository loans;
    private final IdGenerator copyIds = new IdGenerator("copy");
    private final IdGenerator branchIds = new IdGenerator("branch");

    public CatalogService(BookRepository books, BranchRepository branches, LoanRepository loans) {
        this.books = Objects.requireNonNull(books, "books");
        this.branches = Objects.requireNonNull(branches, "branches");
        this.loans = Objects.requireNonNull(loans, "loans");
    }

    // ------------------------------------------------------------------
    // Branches
    // ------------------------------------------------------------------

    public Branch addBranch(String name) {
        Branch branch = new Branch(branchIds.next(), name);
        branches.save(branch);
        log.info("Added branch {} ('{}')", branch.getBranchId(), branch.getName());
        return branch;
    }

    public Branch getBranch(String branchId) {
        return branches.findById(branchId)
                .orElseThrow(() -> new BranchNotFoundException("no branch with id " + branchId));
    }

    public List<Branch> getBranches() {
        return branches.findAll();
    }

    // ------------------------------------------------------------------
    // Books
    // ------------------------------------------------------------------

    /** Catalogues a new title and stocks {@code copies} copies at a branch. */
    public Book addBook(Book book, String branchId, int copies) {
        Objects.requireNonNull(book, "book");
        if (books.existsByIsbn(book.getIsbn())) {
            throw new DuplicateIsbnException("book with ISBN " + book.getIsbn() + " is already catalogued");
        }
        getBranch(branchId);
        if (copies < 1) {
            throw new IllegalArgumentException("a new title needs at least one copy");
        }
        books.save(book);
        for (int i = 0; i < copies; i++) {
            books.saveCopy(new BookCopy(copyIds.next(), book, branchId));
        }
        log.info("Catalogued '{}' (ISBN {}) with {} copy/copies at branch {}",
                book.getTitle(), book.getIsbn(), copies, branchId);
        return book;
    }

    /** Catalogues a title with a single copy. */
    public Book addBook(Book book, String branchId) {
        return addBook(book, branchId, 1);
    }

    /** Adds one more copy of an existing title to a branch. */
    public BookCopy addCopy(String isbn, String branchId) {
        Book book = getBook(isbn);
        getBranch(branchId);
        BookCopy copy = books.saveCopy(new BookCopy(copyIds.next(), book, branchId));
        log.info("Added copy {} of '{}' to branch {}", copy.getCopyId(), book.getTitle(), branchId);
        return copy;
    }

    /**
     * Removes a title and all of its copies. A title that is currently on loan
     * cannot be removed: the copies have to come back first.
     */
    public void removeBook(String isbn) {
        Book book = getBook(isbn);
        boolean onLoan = books.copiesOf(isbn).stream()
                .anyMatch(copy -> loans.findActiveByCopy(copy.getCopyId()).isPresent());
        if (onLoan) {
            throw new InvalidOperationException(
                    "'" + book.getTitle() + "' still has copies on loan and cannot be removed");
        }
        books.delete(isbn);
        log.info("Removed '{}' (ISBN {}) and all of its copies", book.getTitle(), isbn);
    }

    /**
     * Updates the editable details of a title. A {@code null} argument leaves
     * that field untouched.
     */
    public Book updateBook(String isbn, String title, String author, Integer publicationYear, String genre) {
        Book book = getBook(isbn);
        Book updated = book;
        if (title != null) {
            updated = updated.withTitle(title);
        }
        if (author != null) {
            updated = updated.withAuthor(author);
        }
        if (publicationYear != null) {
            updated = updated.withPublicationYear(publicationYear);
        }
        if (genre != null) {
            updated = updated.withGenre(genre);
        }
        Book saved = updated;
        books.save(saved);
        books.copiesOf(isbn).forEach(copy -> copy.rebindTo(saved));
        log.info("Updated title {} -> '{}'", isbn, updated.getTitle());
        return updated;
    }

    public Book getBook(String isbn) {
        return books.findByIsbn(isbn)
                .orElseThrow(() -> new BookNotFoundException("no book with ISBN " + isbn));
    }

    public List<Book> getAllBooks() {
        return books.findAll();
    }

    /** Returns every title matching the supplied strategy. */
    public List<Book> search(BookSearchStrategy strategy) {
        Objects.requireNonNull(strategy, "strategy");
        List<Book> matches = books.findAll().stream().filter(strategy::matches).toList();
        log.debug("Search [{}] matched {} title(s)", strategy.describe(), matches.size());
        return matches;
    }

    // ------------------------------------------------------------------
    // Inventory
    // ------------------------------------------------------------------

    public List<BookCopy> copiesOf(String isbn) {
        getBook(isbn);
        return books.copiesOf(isbn);
    }

    public List<BookCopy> availableCopies(String isbn, String branchId) {
        getBook(isbn);
        return branchId == null ? books.availableCopiesOf(isbn) : books.availableCopiesOf(isbn, branchId);
    }

    public int availableCount(String isbn) {
        return books.availableCount(isbn);
    }

    public int borrowedCount(String isbn) {
        return books.borrowedCount(isbn);
    }

    /**
     * Moves available copies of one title from one branch to another. Copies
     * that are on loan stay where they are until they come back.
     */
    public void transfer(String isbn, String fromBranchId, String toBranchId, int copies) {
        Book book = getBook(isbn);
        getBranch(fromBranchId);
        getBranch(toBranchId);
        if (fromBranchId.equals(toBranchId)) {
            throw new InvalidOperationException("source and destination branch are the same");
        }
        if (copies < 1) {
            throw new IllegalArgumentException("copies to transfer must be at least 1");
        }
        List<BookCopy> movable = books.availableCopiesOf(isbn, fromBranchId);
        if (movable.size() < copies) {
            throw new BookNotAvailableException(
                    "only %d available copy/copies of '%s' at branch %s, cannot transfer %d"
                            .formatted(movable.size(), book.getTitle(), fromBranchId, copies));
        }
        for (int i = 0; i < copies; i++) {
            BookCopy copy = movable.get(i);
            copy.moveTo(toBranchId);
            log.info("Transferred copy {} of '{}' from {} to {}", copy.getCopyId(), book.getTitle(),
                    fromBranchId, toBranchId);
        }
    }
}
