package com.airtribe.library.exception;

/** No copy of the title can be lent right now. */
public class BookNotAvailableException extends LibraryException {

    public BookNotAvailableException(String message) {
        super(message);
    }
}
