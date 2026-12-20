package com.airtribe.library.exception;

/** No active loan exists for the requested copy or patron. */
public class LoanNotFoundException extends LibraryException {

    public LoanNotFoundException(String message) {
        super(message);
    }
}
