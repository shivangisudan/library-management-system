package com.airtribe.library.exception;

/** Base type for every recoverable rule violation in the library. */
public class LibraryException extends RuntimeException {

    public LibraryException(String message) {
        super(message);
    }
}
