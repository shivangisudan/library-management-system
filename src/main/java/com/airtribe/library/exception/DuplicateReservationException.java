package com.airtribe.library.exception;

/** The patron already has a reservation for this title. */
public class DuplicateReservationException extends LibraryException {

    public DuplicateReservationException(String message) {
        super(message);
    }
}
