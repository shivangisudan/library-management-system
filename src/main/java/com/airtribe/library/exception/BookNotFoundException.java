package com.airtribe.library.exception;

/** No book exists for the requested ISBN. */
public class BookNotFoundException extends LibraryException {

    public BookNotFoundException(String message) {
        super(message);
    }
}
