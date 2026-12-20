package com.airtribe.library.factory;

import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Loan;
import com.airtribe.library.util.IdGenerator;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Factory for loans.
 *
 * <p>Keeping loan creation in one place means the loan period and the id scheme
 * are decided once. A future policy ("faculty borrow for 28 days") can be added
 * here without touching the lending service.</p>
 */
public class LoanFactory {

    private final IdGenerator idGenerator;
    private final int loanPeriodDays;

    public LoanFactory(int loanPeriodDays) {
        this(new IdGenerator("loan"), loanPeriodDays);
    }

    public LoanFactory(IdGenerator idGenerator, int loanPeriodDays) {
        if (loanPeriodDays < 1) {
            throw new IllegalArgumentException("loan period must be at least one day");
        }
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
        this.loanPeriodDays = loanPeriodDays;
    }

    public Loan createLoan(BookCopy copy, String patronId, LocalDate borrowedOn) {
        return new Loan(
                idGenerator.next(),
                copy,
                patronId,
                borrowedOn,
                borrowedOn.plusDays(loanPeriodDays));
    }

    public int getLoanPeriodDays() {
        return loanPeriodDays;
    }
}
