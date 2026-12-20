package com.airtribe.library.search;

import com.airtribe.library.model.Book;

import java.util.Objects;

/** Exact match on the ISBN, ignoring hyphens and case. */
public class IsbnSearchStrategy implements BookSearchStrategy {

    private final String query;

    public IsbnSearchStrategy(String query) {
        this.query = normalise(Objects.requireNonNull(query, "query"));
    }

    @Override
    public boolean matches(Book book) {
        return normalise(book.getIsbn()).equals(query);
    }

    @Override
    public String describe() {
        return "isbn equals '" + query + "'";
    }

    private static String normalise(String value) {
        return value.replace("-", "").replace(" ", "").toLowerCase();
    }
}
