package com.airtribe.library.recommend;

import com.airtribe.library.model.Book;
import com.airtribe.library.model.Patron;

import java.util.Collection;
import java.util.List;

/**
 * Strategy for turning a patron's borrowing history into suggestions.
 *
 * <p>Two implementations ship with the project (genre affinity and author
 * affinity) and the service takes whichever is injected, so the rule can be
 * swapped without changing the service or its callers.</p>
 */
public interface RecommendationStrategy {

    List<Book> recommend(Patron patron, Collection<Book> catalogue, int limit);

    default String name() {
        return getClass().getSimpleName();
    }
}
