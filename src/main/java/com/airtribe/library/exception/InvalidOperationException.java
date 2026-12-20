package com.airtribe.library.exception;

/** The request is well formed but not allowed in the current state. */
public class InvalidOperationException extends LibraryException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
