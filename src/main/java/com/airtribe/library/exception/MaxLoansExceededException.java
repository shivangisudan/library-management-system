package com.airtribe.library.exception;

/** The patron already holds the maximum number of loans. */
public class MaxLoansExceededException extends LibraryException {

    public MaxLoansExceededException(String message) {
        super(message);
    }
}
