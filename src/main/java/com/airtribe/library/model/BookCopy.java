package com.airtribe.library.model;

import java.util.Objects;

/**
 * One physical copy of a {@link Book}, held at a branch.
 *
 * <p>A title can exist in several copies and in several branches; each copy has
 * its own identifier and its own lifecycle, which is what makes borrowing and
 * transferring possible without touching the bibliographic record.</p>
 */
public class BookCopy {

    /** Lifecycle of a single physical copy. */
    public enum Status {
        AVAILABLE,
        BORROWED,
        IN_TRANSIT
    }

    private final String copyId;
    private Book book;
    private String branchId;
    private Status status;

    public BookCopy(String copyId, Book book, String branchId) {
        this.copyId = Objects.requireNonNull(copyId, "copyId");
        this.book = Objects.requireNonNull(book, "book");
        this.branchId = Objects.requireNonNull(branchId, "branchId");
        this.status = Status.AVAILABLE;
    }

    public String getCopyId() {
        return copyId;
    }

    /**
     * Re-points the copy at an updated bibliographic record. Copies share the
     * title's identity (the ISBN never changes), so an edit of the title,
     * author, year or genre has to be visible through every copy.
     */
    public void rebindTo(Book updatedBook) {
        this.book = Objects.requireNonNull(updatedBook, "updatedBook");
    }

    public Book getBook() {
        return book;
    }

    public String getBranchId() {
        return branchId;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isAvailable() {
        return status == Status.AVAILABLE;
    }

    public void markBorrowed() {
        this.status = Status.BORROWED;
    }

    public void markAvailable() {
        this.status = Status.AVAILABLE;
    }

    /**
     * Moves the copy to another branch. Only an available copy can move: a copy
     * that is on loan has to come back before it can be transferred.
     */
    public void moveTo(String destinationBranchId) {
        if (!isAvailable()) {
            throw new IllegalStateException("copy " + copyId + " is not available for transfer");
        }
        this.branchId = Objects.requireNonNull(destinationBranchId, "destinationBranchId");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BookCopy copy)) {
            return false;
        }
        return copyId.equals(copy.copyId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(copyId);
    }

    @Override
    public String toString() {
        return "BookCopy{copyId='%s', isbn='%s', branch='%s', status=%s}"
                .formatted(copyId, book.getIsbn(), branchId, status);
    }
}
