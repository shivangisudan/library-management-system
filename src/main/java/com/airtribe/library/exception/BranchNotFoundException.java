package com.airtribe.library.exception;

/** No branch exists for the requested id. */
public class BranchNotFoundException extends LibraryException {

    public BranchNotFoundException(String message) {
        super(message);
    }
}
