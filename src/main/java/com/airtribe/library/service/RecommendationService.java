package com.airtribe.library.service;

import com.airtribe.library.exception.PatronNotFoundException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.Patron;
import com.airtribe.library.recommend.GenreAffinityRecommendationStrategy;
import com.airtribe.library.recommend.RecommendationStrategy;
import com.airtribe.library.repository.BookRepository;
import com.airtribe.library.repository.PatronRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * Turns a patron's borrowing history into suggestions using an injected
 * {@link RecommendationStrategy}, so the rule is a policy rather than a
 * hard-coded behaviour of the service.
 */
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    private final BookRepository books;
    private final PatronRepository patrons;
    private final RecommendationStrategy strategy;

    public RecommendationService(BookRepository books, PatronRepository patrons) {
        this(books, patrons, new GenreAffinityRecommendationStrategy());
    }

    public RecommendationService(BookRepository books, PatronRepository patrons, RecommendationStrategy strategy) {
        this.books = Objects.requireNonNull(books, "books");
        this.patrons = Objects.requireNonNull(patrons, "patrons");
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }

    public List<Book> recommendFor(String patronId, int limit) {
        Patron patron = patrons.findById(patronId)
                .orElseThrow(() -> new PatronNotFoundException("no patron with id " + patronId));
        List<Book> recommendations = strategy.recommend(patron, books.findAll(), limit);
        log.info("Recommended {} title(s) to patron {} using {}",
                recommendations.size(), patronId, strategy.name());
        return recommendations;
    }
}
