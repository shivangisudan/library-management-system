package com.airtribe.library.exception;

/** A book with the same ISBN is already catalogued. */
public class DuplicateIsbnException extends LibraryException {

    public DuplicateIsbnException(String message) {
        super(message);
    }
}
