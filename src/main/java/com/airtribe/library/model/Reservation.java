package com.airtribe.library.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A patron's place in the queue for a title that is currently fully lent out.
 *
 * <p>Reservations are served first come, first served. When a copy comes back
 * the head of the queue is marked {@link Status#READY} and the patron is
 * notified through the observer registered on the reservation service.</p>
 */
public class Reservation {

    public enum Status {
        WAITING,
        READY,
        FULFILLED,
        CANCELLED
    }

    private final String reservationId;
    private final Book book;
    private final String patronId;
    private final LocalDate reservedOn;
    private Status status;

    public Reservation(String reservationId, Book book, String patronId, LocalDate reservedOn) {
        this.reservationId = Objects.requireNonNull(reservationId, "reservationId");
        this.book = Objects.requireNonNull(book, "book");
        this.patronId = Objects.requireNonNull(patronId, "patronId");
        this.reservedOn = Objects.requireNonNull(reservedOn, "reservedOn");
        this.status = Status.WAITING;
    }

    public String getReservationId() {
        return reservationId;
    }

    public Book getBook() {
        return book;
    }

    public String getPatronId() {
        return patronId;
    }

    public LocalDate getReservedOn() {
        return reservedOn;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isWaiting() {
        return status == Status.WAITING;
    }

    public void markReady() {
        this.status = Status.READY;
    }

    public void markFulfilled() {
        this.status = Status.FULFILLED;
    }

    public void cancel() {
        this.status = Status.CANCELLED;
    }

    @Override
    public String toString() {
        return "Reservation{id='%s', isbn='%s', patron='%s', status=%s}"
                .formatted(reservationId, book.getIsbn(), patronId, status);
    }
}
