package com.airtribe.library.recommend;

import com.airtribe.library.model.Book;
import com.airtribe.library.model.Patron;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Recommends titles from the genres the patron reads most, skipping anything
 * already borrowed.
 *
 * <p>Each past loan adds one point to its genre; ties are broken by title so the
 * output is stable. O(history + catalogue) time, O(catalogue) space.</p>
 */
public class GenreAffinityRecommendationStrategy implements RecommendationStrategy {

    @Override
    public List<Book> recommend(Patron patron, Collection<Book> catalogue, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Map<String, Integer> genreScores = new HashMap<>();
        patron.getBorrowingHistory().forEach(loan -> genreScores.merge(
                loan.getCopy().getBook().getGenre(), 1, Integer::sum));

        Set<String> alreadyBorrowed = new HashSet<>(patron.borrowedIsbns());

        List<Book> ranked = new ArrayList<>();
        for (Book book : catalogue) {
            if (!alreadyBorrowed.contains(book.getIsbn()) && genreScores.containsKey(book.getGenre())) {
                ranked.add(book);
            }
        }
        ranked.sort(Comparator
                .comparingInt((Book book) -> genreScores.getOrDefault(book.getGenre(), 0)).reversed()
                .thenComparing(Book::getTitle));

        return ranked.size() <= limit ? List.copyOf(ranked) : List.copyOf(ranked.subList(0, limit));
    }
}
