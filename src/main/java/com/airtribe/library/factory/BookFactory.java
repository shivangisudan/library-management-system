package com.airtribe.library.factory;

import com.airtribe.library.model.Book;

/**
 * Factory for catalogued titles.
 *
 * <p>Callers hand over the raw data they have (an ISBN from a spreadsheet, a
 * title, an author, a year) and the factory applies the same validation and
 * defaults every time, so a book can never be created half-initialised.</p>
 */
public final class BookFactory {

    private BookFactory() {
    }

    public static Book createBook(String isbn, String title, String author, int publicationYear) {
        return createBook(isbn, title, author, publicationYear, "UNCLASSIFIED");
    }

    public static Book createBook(String isbn, String title, String author, int publicationYear, String genre) {
        return Book.builder()
                .isbn(isbn)
                .title(title)
                .author(author)
                .publicationYear(publicationYear)
                .genre(genre)
                .build();
    }
}
