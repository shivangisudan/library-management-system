package com.airtribe.library.model;

import java.time.Year;
import java.util.Objects;

/**
 * A catalogued title. A {@code Book} is the bibliographic record; the physical
 * copies a library owns are modelled separately by {@link BookCopy}.
 *
 * <p>Instances are immutable and built through {@link Book.Builder}.</p>
 */
public final class Book {

    private final String isbn;
    private final String title;
    private final String author;
    private final int publicationYear;
    private final String genre;

    private Book(Builder builder) {
        this.isbn = builder.isbn;
        this.title = builder.title;
        this.author = builder.author;
        this.publicationYear = builder.publicationYear;
        this.genre = builder.genre;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public String getGenre() {
        return genre;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Returns a copy of this book with a different title. */
    public Book withTitle(String newTitle) {
        return toBuilder().title(newTitle).build();
    }

    /** Returns a copy of this book with a different author. */
    public Book withAuthor(String newAuthor) {
        return toBuilder().author(newAuthor).build();
    }

    /** Returns a copy of this book with a different publication year. */
    public Book withPublicationYear(int newYear) {
        return toBuilder().publicationYear(newYear).build();
    }

    /** Returns a copy of this book with a different genre. */
    public Book withGenre(String newGenre) {
        return toBuilder().genre(newGenre).build();
    }

    public Builder toBuilder() {
        return new Builder()
                .isbn(isbn)
                .title(title)
                .author(author)
                .publicationYear(publicationYear)
                .genre(genre);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Book book)) {
            return false;
        }
        return isbn.equals(book.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return "Book{isbn='%s', title='%s', author='%s', year=%d, genre='%s'}"
                .formatted(isbn, title, author, publicationYear, genre);
    }

    /**
     * Validating builder for {@link Book}. Keeps every construction path honest:
     * an ISBN, title and author are mandatory, the year must be plausible and the
     * genre defaults to {@code UNCLASSIFIED}.
     */
    public static final class Builder {
        private static final int FIRST_PRINTED_YEAR = 1450;

        private String isbn;
        private String title;
        private String author;
        private int publicationYear;
        private String genre = "UNCLASSIFIED";

        private Builder() {
        }

        public Builder isbn(String isbn) {
            this.isbn = requireText(isbn, "isbn");
            return this;
        }

        public Builder title(String title) {
            this.title = requireText(title, "title");
            return this;
        }

        public Builder author(String author) {
            this.author = requireText(author, "author");
            return this;
        }

        public Builder publicationYear(int publicationYear) {
            this.publicationYear = publicationYear;
            return this;
        }

        public Builder genre(String genre) {
            this.genre = (genre == null || genre.isBlank()) ? "UNCLASSIFIED" : genre.trim();
            return this;
        }

        public Book build() {
            if (isbn == null || title == null || author == null) {
                throw new IllegalStateException("isbn, title and author are required");
            }
            int latest = Year.now().getValue() + 1;
            if (publicationYear < FIRST_PRINTED_YEAR || publicationYear > latest) {
                throw new IllegalArgumentException(
                        "publication year must be between %d and %d but was %d"
                                .formatted(FIRST_PRINTED_YEAR, latest, publicationYear));
            }
            return new Book(this);
        }

        private static String requireText(String value, String field) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(field + " must not be blank");
            }
            return value.trim();
        }
    }
}
