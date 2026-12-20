package com.airtribe.library;

import com.airtribe.library.exception.BookNotAvailableException;
import com.airtribe.library.exception.BookNotFoundException;
import com.airtribe.library.exception.InvalidOperationException;
import com.airtribe.library.exception.LoanNotFoundException;
import com.airtribe.library.exception.MaxLoansExceededException;
import com.airtribe.library.exception.PatronNotFoundException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.Branch;
import com.airtribe.library.model.Loan;
import com.airtribe.library.model.Patron;
import com.airtribe.library.support.TestLibrary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Lending: checkout, return and overdue rules")
class LendingServiceTest {

    private TestLibrary library;
    private Branch central;
    private Book book;
    private Patron asha;
    private Patron rahul;

    @BeforeEach
    void setUp() {
        library = new TestLibrary();
        central = library.addBranch("Central");
        book = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId(), 2);
        asha = library.patronService.registerPatron("Asha Menon", "asha@example.com");
        rahul = library.patronService.registerPatron("Rahul Iyer", "rahul@example.com");
    }

    @Test
    @DisplayName("checkout marks a copy as borrowed, opens a loan and records history")
    void checkout() {
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId(), central.getBranchId());

        assertEquals(Loan.Status.ACTIVE, loan.getStatus());
        assertEquals(1, library.catalog.borrowedCount(book.getIsbn()));
        assertEquals(1, library.catalog.availableCount(book.getIsbn()));
        assertEquals(1, asha.getBorrowingHistory().size());
        assertEquals(TestLibrary.NOW.atZone(ZoneOffset.UTC).toLocalDate().plusDays(TestLibrary.LOAN_DAYS),
                loan.getDueOn());
    }

    @Test
    @DisplayName("checkout fails when every copy is already out")
    void checkoutFailsWhenNoCopyIsAvailable() {
        Book single = library.addBook("978-2", "Refactoring", "Martin Fowler", 2018,
                "Software Engineering", central.getBranchId(), 1);
        library.lending.checkout(single.getIsbn(), asha.getPatronId());

        assertThrows(BookNotAvailableException.class,
                () -> library.lending.checkout(single.getIsbn(), rahul.getPatronId()));
    }

    @Test
    @DisplayName("checkout of an unknown title or patron is reported")
    void checkoutRejectsUnknownIds() {
        assertThrows(BookNotFoundException.class,
                () -> library.lending.checkout("no-such-isbn", asha.getPatronId()));
        assertThrows(PatronNotFoundException.class,
                () -> library.lending.checkout(book.getIsbn(), "patron-404"));
    }

    @Test
    @DisplayName("a patron cannot exceed their borrowing limit")
    void borrowingLimitIsEnforced() {
        Patron limited = library.patronService.registerPatron("Meera Nair", "meera@example.com", 1);
        library.lending.checkout(book.getIsbn(), limited.getPatronId());

        assertThrows(MaxLoansExceededException.class,
                () -> library.lending.checkout(book.getIsbn(), limited.getPatronId()));
    }

    @Test
    @DisplayName("checkout can be restricted to one branch")
    void checkoutFromSpecificBranch() {
        Branch riverside = library.addBranch("Riverside");

        assertThrows(BookNotAvailableException.class,
                () -> library.lending.checkout(book.getIsbn(), asha.getPatronId(), riverside.getBranchId()));

        library.catalog.transfer(book.getIsbn(), central.getBranchId(), riverside.getBranchId(), 1);
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId(), riverside.getBranchId());

        assertEquals(riverside.getBranchId(), loan.getCopy().getBranchId());
    }

    @Test
    @DisplayName("return closes the loan and puts the copy back on the shelf")
    void returnBook() {
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId());

        Loan returned = library.lending.returnBook(loan.getCopy().getCopyId());

        assertEquals(Loan.Status.RETURNED, returned.getStatus());
        assertNotNull(returned.getReturnedOn());
        assertEquals(2, library.catalog.availableCount(book.getIsbn()));
        assertTrue(library.lending.activeLoans(asha.getPatronId()).isEmpty());
        assertEquals(1, library.lending.loanHistory(asha.getPatronId()).size());
    }

    @Test
    @DisplayName("returning the same copy twice is refused")
    void doubleReturnIsRefused() {
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId());
        library.lending.returnBook(loan.getCopy().getCopyId());

        assertThrows(LoanNotFoundException.class,
                () -> library.lending.returnBook(loan.getCopy().getCopyId()));
    }

    @Test
    @DisplayName("overdue loans are detected against the current date")
    void overdueDetection() {
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId());

        assertFalse(library.lending.isOverdue(loan));

        Clock later = Clock.offset(TestLibrary.CLOCK, Duration.ofDays(TestLibrary.LOAN_DAYS + 1));
        assertTrue(library.lendingAt(later).isOverdue(loan));
        assertEquals(1, library.lendingAt(later).overdueLoans().size());
    }

    @Test
    @DisplayName("a title with copies on loan cannot be removed from the catalogue")
    void removeBookRefusedWhileOnLoan() {
        library.lending.checkout(book.getIsbn(), asha.getPatronId());

        assertThrows(InvalidOperationException.class, () -> library.catalog.removeBook(book.getIsbn()));
    }
}
