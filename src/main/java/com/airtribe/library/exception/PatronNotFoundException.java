package com.airtribe.library.exception;

/** No patron exists for the requested id. */
public class PatronNotFoundException extends LibraryException {

    public PatronNotFoundException(String message) {
        super(message);
    }
}
