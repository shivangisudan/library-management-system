package com.airtribe.library.search;

import com.airtribe.library.model.Book;

import java.util.Objects;

/** Case-insensitive substring match on the title. */
public class TitleSearchStrategy implements BookSearchStrategy {

    private final String query;

    public TitleSearchStrategy(String query) {
        this.query = Objects.requireNonNull(query, "query").trim().toLowerCase();
    }

    @Override
    public boolean matches(Book book) {
        return book.getTitle().toLowerCase().contains(query);
    }

    @Override
    public String describe() {
        return "title contains '" + query + "'";
    }
}
