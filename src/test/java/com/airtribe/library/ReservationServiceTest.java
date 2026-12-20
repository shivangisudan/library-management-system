package com.airtribe.library;

import com.airtribe.library.exception.BookNotAvailableException;
import com.airtribe.library.exception.DuplicateReservationException;
import com.airtribe.library.exception.InvalidOperationException;
import com.airtribe.library.exception.ReservationNotFoundException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.Branch;
import com.airtribe.library.model.Loan;
import com.airtribe.library.model.Patron;
import com.airtribe.library.model.Reservation;
import com.airtribe.library.support.TestLibrary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Reservations: queue, notification and holds")
class ReservationServiceTest {

    private TestLibrary library;
    private Branch central;
    private Book book;
    private Patron asha;
    private Patron rahul;
    private Patron meera;

    @BeforeEach
    void setUp() {
        library = new TestLibrary();
        central = library.addBranch("Central");
        book = library.addBook("978-1", "The Pragmatic Programmer", "David Thomas", 2019,
                "Software Engineering", central.getBranchId(), 1);
        asha = library.patronService.registerPatron("Asha Menon", "asha@example.com");
        rahul = library.patronService.registerPatron("Rahul Iyer", "rahul@example.com");
        meera = library.patronService.registerPatron("Meera Nair", "meera@example.com");
    }

    @Test
    @DisplayName("a reservation can be placed only when no copy is available")
    void reserveOnlyWhenUnavailable() {
        assertThrows(InvalidOperationException.class,
                () -> library.reservations.reserve(book.getIsbn(), meera.getPatronId()));

        library.lending.checkout(book.getIsbn(), asha.getPatronId());
        Reservation reservation = library.reservations.reserve(book.getIsbn(), meera.getPatronId());

        assertEquals(Reservation.Status.WAITING, reservation.getStatus());
        assertEquals(1, library.reservations.reservationsFor(book.getIsbn()).size());
    }

    @Test
    @DisplayName("the same patron cannot queue twice for one title")
    void duplicateReservationIsRejected() {
        library.lending.checkout(book.getIsbn(), asha.getPatronId());
        library.reservations.reserve(book.getIsbn(), meera.getPatronId());

        assertThrows(DuplicateReservationException.class,
                () -> library.reservations.reserve(book.getIsbn(), meera.getPatronId()));
    }

    @Test
    @DisplayName("a return notifies the patron at the head of the queue")
    void returnNotifiesHeadOfQueue() {
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId());
        Reservation reservation = library.reservations.reserve(book.getIsbn(), meera.getPatronId());

        library.lending.returnBook(loan.getCopy().getCopyId());

        assertEquals(Reservation.Status.READY, reservation.getStatus());
        assertEquals(1, library.observer.count());
        assertTrue(library.observer.getMessages().get(0).contains(meera.getPatronId()));
        assertTrue(library.observer.getMessages().get(0).contains("The Pragmatic Programmer"));
    }

    @Test
    @DisplayName("the queue is served first come, first served")
    void queueIsFifo() {
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId());
        Reservation first = library.reservations.reserve(book.getIsbn(), meera.getPatronId());
        Reservation second = library.reservations.reserve(book.getIsbn(), rahul.getPatronId());

        library.lending.returnBook(loan.getCopy().getCopyId());

        assertEquals(Reservation.Status.READY, first.getStatus());
        assertEquals(Reservation.Status.WAITING, second.getStatus());
        assertEquals(1, library.observer.count());
        assertTrue(library.observer.getMessages().get(0).contains(meera.getPatronId()));

        Loan meeraLoan = library.lending.checkout(book.getIsbn(), meera.getPatronId());
        library.lending.returnBook(meeraLoan.getCopy().getCopyId());

        assertEquals(Reservation.Status.READY, second.getStatus());
        assertEquals(2, library.observer.count());
        assertTrue(library.observer.getMessages().get(1).contains(rahul.getPatronId()));
    }

    @Test
    @DisplayName("a ready reservation holds the returned copy for that patron")
    void readyReservationBlocksOtherPatrons() {
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId());
        library.reservations.reserve(book.getIsbn(), meera.getPatronId());
        library.lending.returnBook(loan.getCopy().getCopyId());

        assertThrows(BookNotAvailableException.class,
                () -> library.lending.checkout(book.getIsbn(), rahul.getPatronId()));

        Loan meeraLoan = library.lending.checkout(book.getIsbn(), meera.getPatronId());
        assertEquals(meera.getPatronId(), meeraLoan.getPatronId());
        assertTrue(library.reservations.readyReservations().isEmpty());
    }

    @Test
    @DisplayName("cancelling a reservation lets the next patron borrow the copy")
    void cancelReleasesTheHold() {
        Loan loan = library.lending.checkout(book.getIsbn(), asha.getPatronId());
        Reservation reservation = library.reservations.reserve(book.getIsbn(), meera.getPatronId());
        library.lending.returnBook(loan.getCopy().getCopyId());

        library.reservations.cancel(reservation.getReservationId());

        assertEquals(Reservation.Status.CANCELLED, reservation.getStatus());
        assertTrue(library.reservations.readyReservations().isEmpty());
        Loan rahulLoan = library.lending.checkout(book.getIsbn(), rahul.getPatronId());
        assertEquals(rahul.getPatronId(), rahulLoan.getPatronId());
    }

    @Test
    @DisplayName("cancelling an unknown reservation is reported")
    void cancelUnknownReservation() {
        assertThrows(ReservationNotFoundException.class, () -> library.reservations.cancel("res-404"));
    }
}
