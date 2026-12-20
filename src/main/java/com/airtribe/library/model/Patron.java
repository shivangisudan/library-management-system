package com.airtribe.library.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A library member.
 *
 * <p>The patron owns its borrowing history (every loan it has ever taken) and
 * its own borrowing limit, so the lending rules can vary per member without the
 * lending service knowing why.</p>
 */
public class Patron {

    public static final int DEFAULT_MAX_LOANS = 5;

    private final String patronId;
    private String name;
    private String email;
    private int maxLoans;
    private final List<Loan> borrowingHistory = new ArrayList<>();

    public Patron(String patronId, String name, String email) {
        this(patronId, name, email, DEFAULT_MAX_LOANS);
    }

    public Patron(String patronId, String name, String email, int maxLoans) {
        this.patronId = Objects.requireNonNull(patronId, "patronId");
        this.name = requireText(name, "name");
        this.email = requireText(email, "email");
        this.maxLoans = requirePositive(maxLoans);
    }

    public String getPatronId() {
        return patronId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public int getMaxLoans() {
        return maxLoans;
    }

    public List<Loan> getBorrowingHistory() {
        return Collections.unmodifiableList(borrowingHistory);
    }

    public void updateDetails(String newName, String newEmail) {
        this.name = requireText(newName, "name");
        this.email = requireText(newEmail, "email");
    }

    public void updateMaxLoans(int newMaxLoans) {
        this.maxLoans = requirePositive(newMaxLoans);
    }

    /** Records a loan in the patron's history. Called by the lending service. */
    public void recordLoan(Loan loan) {
        borrowingHistory.add(Objects.requireNonNull(loan, "loan"));
    }

    /** Number of loans that have not been returned yet. */
    public long activeLoanCount() {
        return borrowingHistory.stream().filter(Loan::isActive).count();
    }

    public boolean hasReachedLoanLimit() {
        return activeLoanCount() >= maxLoans;
    }

    /** Distinct ISBNs this patron has ever borrowed, most recent last. */
    public List<String> borrowedIsbns() {
        return borrowingHistory.stream()
                .map(loan -> loan.getCopy().getBook().getIsbn())
                .distinct()
                .toList();
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static int requirePositive(int value) {
        if (value < 1) {
            throw new IllegalArgumentException("max loans must be at least 1");
        }
        return value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Patron patron)) {
            return false;
        }
        return patronId.equals(patron.patronId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(patronId);
    }

    @Override
    public String toString() {
        return "Patron{patronId='%s', name='%s', email='%s', maxLoans=%d}"
                .formatted(patronId, name, email, maxLoans);
    }
}
