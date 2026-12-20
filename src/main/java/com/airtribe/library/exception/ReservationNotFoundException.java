package com.airtribe.library.exception;

/** No reservation exists for the requested id. */
public class ReservationNotFoundException extends LibraryException {

    public ReservationNotFoundException(String message) {
        super(message);
    }
}
