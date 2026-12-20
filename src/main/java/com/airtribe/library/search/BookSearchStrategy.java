package com.airtribe.library.search;

import com.airtribe.library.model.Book;

/**
 * Strategy for deciding whether a book matches a search request.
 *
 * <p>Each concrete strategy answers one kind of question ("is this the author?",
 * "is this the ISBN?") and the catalog service only filters with it, so new
 * search modes never require changing the service.</p>
 */
@FunctionalInterface
public interface BookSearchStrategy {

    boolean matches(Book book);

    /** Human readable description used in logs and in the demo output. */
    default String describe() {
        return getClass().getSimpleName();
    }
}
