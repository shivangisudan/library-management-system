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
 * Recommends other titles by authors the patron has already borrowed, then
 * fills the rest of the list with the most borrowed genres.
 */
public class AuthorAffinityRecommendationStrategy implements RecommendationStrategy {

    @Override
    public List<Book> recommend(Patron patron, Collection<Book> catalogue, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Map<String, Integer> authorScores = new HashMap<>();
        Map<String, Integer> genreScores = new HashMap<>();
        patron.getBorrowingHistory().forEach(loan -> {
            Book book = loan.getCopy().getBook();
            authorScores.merge(book.getAuthor(), 1, Integer::sum);
            genreScores.merge(book.getGenre(), 1, Integer::sum);
        });

        Set<String> alreadyBorrowed = new HashSet<>(patron.borrowedIsbns());

        List<Book> candidates = new ArrayList<>();
        for (Book book : catalogue) {
            if (!alreadyBorrowed.contains(book.getIsbn())) {
                candidates.add(book);
            }
        }
        candidates.sort(Comparator
                .comparingInt((Book book) -> authorScores.getOrDefault(book.getAuthor(), 0)).reversed()
                .thenComparing(Comparator.comparingInt(
                        (Book book) -> genreScores.getOrDefault(book.getGenre(), 0)).reversed())
                .thenComparing(Book::getTitle));

        List<Book> ranked = candidates.stream()
                .filter(book -> authorScores.containsKey(book.getAuthor())
                        || genreScores.containsKey(book.getGenre()))
                .toList();

        return ranked.size() <= limit ? List.copyOf(ranked) : List.copyOf(ranked.subList(0, limit));
    }
}
