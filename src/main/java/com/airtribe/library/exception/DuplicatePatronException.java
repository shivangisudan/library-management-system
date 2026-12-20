package com.airtribe.library.exception;

/** A patron with the same email is already registered. */
public class DuplicatePatronException extends LibraryException {

    public DuplicatePatronException(String message) {
        super(message);
    }
}
