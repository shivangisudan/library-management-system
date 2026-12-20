package com.airtribe.library.model;

import java.time.LocalDate;
import java.util.Objects;

/** A checkout: one copy lent to one patron for a fixed period. */
public class Loan {

    public enum Status {
        ACTIVE,
        RETURNED
    }

    private final String loanId;
    private final BookCopy copy;
    private final String patronId;
    private final LocalDate borrowedOn;
    private final LocalDate dueOn;
    private LocalDate returnedOn;
    private Status status;

    public Loan(String loanId, BookCopy copy, String patronId, LocalDate borrowedOn, LocalDate dueOn) {
        this.loanId = Objects.requireNonNull(loanId, "loanId");
        this.copy = Objects.requireNonNull(copy, "copy");
        this.patronId = Objects.requireNonNull(patronId, "patronId");
        this.borrowedOn = Objects.requireNonNull(borrowedOn, "borrowedOn");
        this.dueOn = Objects.requireNonNull(dueOn, "dueOn");
        this.status = Status.ACTIVE;
    }

    public String getLoanId() {
        return loanId;
    }

    public BookCopy getCopy() {
        return copy;
    }

    public String getPatronId() {
        return patronId;
    }

    public LocalDate getBorrowedOn() {
        return borrowedOn;
    }

    public LocalDate getDueOn() {
        return dueOn;
    }

    public LocalDate getReturnedOn() {
        return returnedOn;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    public boolean isOverdue(LocalDate asOf) {
        return isActive() && dueOn.isBefore(asOf);
    }

    /** Closes the loan. Returns are idempotent at this level, the service rejects double returns. */
    public void close(LocalDate returnDate) {
        this.returnedOn = Objects.requireNonNull(returnDate, "returnDate");
        this.status = Status.RETURNED;
    }

    @Override
    public String toString() {
        return "Loan{loanId='%s', isbn='%s', copy='%s', patron='%s', due=%s, status=%s}"
                .formatted(loanId, copy.getBook().getIsbn(), copy.getCopyId(), patronId, dueOn, status);
    }
}
