package com.airtribe.library.search;

import com.airtribe.library.model.Book;

import java.util.Objects;

/** Case-insensitive substring match on the author name. */
public class AuthorSearchStrategy implements BookSearchStrategy {

    private final String query;

    public AuthorSearchStrategy(String query) {
        this.query = Objects.requireNonNull(query, "query").trim().toLowerCase();
    }

    @Override
    public boolean matches(Book book) {
        return book.getAuthor().toLowerCase().contains(query);
    }

    @Override
    public String describe() {
        return "author contains '" + query + "'";
    }
}
