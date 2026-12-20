package com.airtribe.library.service;

import com.airtribe.library.exception.BookNotAvailableException;
import com.airtribe.library.exception.BookNotFoundException;
import com.airtribe.library.exception.LoanNotFoundException;
import com.airtribe.library.exception.MaxLoansExceededException;
import com.airtribe.library.exception.PatronNotFoundException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Loan;
import com.airtribe.library.model.Patron;
import com.airtribe.library.model.Reservation;
import com.airtribe.library.factory.LoanFactory;
import com.airtribe.library.repository.BookRepository;
import com.airtribe.library.repository.LoanRepository;
import com.airtribe.library.repository.PatronRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The lending process: checkout and return, including the rules that make the
 * inventory trustworthy (loan limits, one active loan per copy, reservations
 * holding a returned copy for the patron at the head of the queue).
 */
public class LendingService {

    public static final int DEFAULT_LOAN_PERIOD_DAYS = 14;

    private static final Logger log = LoggerFactory.getLogger(LendingService.class);

    private final BookRepository books;
    private final PatronRepository patrons;
    private final LoanRepository loans;
    private final ReservationService reservations;
    private final LoanFactory loanFactory;
    private final Clock clock;

    public LendingService(BookRepository books,
                          PatronRepository patrons,
                          LoanRepository loans,
                          ReservationService reservations) {
        this(books, patrons, loans, reservations,
                new LoanFactory(DEFAULT_LOAN_PERIOD_DAYS), Clock.systemDefaultZone());
    }

    public LendingService(BookRepository books,
                          PatronRepository patrons,
                          LoanRepository loans,
                          ReservationService reservations,
                          LoanFactory loanFactory,
                          Clock clock) {
        this.books = Objects.requireNonNull(books, "books");
        this.patrons = Objects.requireNonNull(patrons, "patrons");
        this.loans = Objects.requireNonNull(loans, "loans");
        this.reservations = Objects.requireNonNull(reservations, "reservations");
        this.loanFactory = Objects.requireNonNull(loanFactory, "loanFactory");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Checks a copy out of any branch that has one available. */
    public Loan checkout(String isbn, String patronId) {
        return checkout(isbn, patronId, null);
    }

    /**
     * Checks a copy out of a specific branch (or any branch when
     * {@code branchId} is {@code null}).
     */
    public Loan checkout(String isbn, String patronId, String branchId) {
        Book book = books.findByIsbn(isbn)
                .orElseThrow(() -> new BookNotFoundException("no book with ISBN " + isbn));
        Patron patron = patrons.findById(patronId)
                .orElseThrow(() -> new PatronNotFoundException("no patron with id " + patronId));

        if (patron.hasReachedLoanLimit()) {
            throw new MaxLoansExceededException(
                    "patron %s already holds %d loan(s), the limit is %d"
                            .formatted(patronId, patron.activeLoanCount(), patron.getMaxLoans()));
        }

        Optional<Reservation> held = reservations.readyReservationFor(isbn);
        if (held.isPresent() && !held.get().getPatronId().equals(patronId)) {
            throw new BookNotAvailableException(
                    "'%s' is being held for another patron".formatted(book.getTitle()));
        }

        List<BookCopy> available = branchId == null
                ? books.availableCopiesOf(isbn)
                : books.availableCopiesOf(isbn, branchId);
        if (available.isEmpty()) {
            throw new BookNotAvailableException(
                    "no available copy of '%s'%s".formatted(
                            book.getTitle(),
                            branchId == null ? "" : " at branch " + branchId));
        }

        BookCopy copy = available.get(0);
        copy.markBorrowed();
        Loan loan = loanFactory.createLoan(copy, patronId, LocalDate.now(clock));
        loans.save(loan);
        patron.recordLoan(loan);
        held.ifPresent(reservation -> reservations.fulfil(isbn, patronId));

        log.info("Checked out copy {} of '{}' to patron {} (loan {}, due {})",
                copy.getCopyId(), book.getTitle(), patronId, loan.getLoanId(), loan.getDueOn());
        return loan;
    }

    /**
     * Returns a copy. The copy becomes available again and, if somebody is
     * waiting for the title, the reservation service is told so it can announce
     * the next patron.
     */
    public Loan returnBook(String copyId) {
        Loan loan = loans.findActiveByCopy(copyId)
                .orElseThrow(() -> new LoanNotFoundException("no active loan for copy " + copyId));
        BookCopy copy = loan.getCopy();
        LocalDate today = LocalDate.now(clock);
        boolean overdue = loan.isOverdue(today);
        loan.close(today);
        copy.markAvailable();
        log.info("Returned copy {} of '{}' by patron {} (loan {}){}",
                copyId, copy.getBook().getTitle(), loan.getPatronId(), loan.getLoanId(),
                overdue ? " [was overdue]" : "");
        reservations.handleReturn(copy.getBook().getIsbn());
        return loan;
    }

    public List<Loan> activeLoans(String patronId) {
        return loans.findActiveByPatron(patronId);
    }

    public List<Loan> loanHistory(String patronId) {
        return loans.findByPatron(patronId);
    }

    public List<Loan> allActiveLoans() {
        return loans.findAllActive();
    }

    public boolean isOverdue(Loan loan) {
        return loan.isOverdue(LocalDate.now(clock));
    }

    public List<Loan> overdueLoans() {
        LocalDate today = LocalDate.now(clock);
        return loans.findAllActive().stream().filter(loan -> loan.isOverdue(today)).toList();
    }
}
