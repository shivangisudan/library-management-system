package com.airtribe.library.search;

import com.airtribe.library.model.Book;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Combines several strategies with a logical AND, which is how "title contains
 * 'design' and author contains 'norman'" is expressed without adding a new
 * strategy class for every combination.
 */
public class CompositeSearchStrategy implements BookSearchStrategy {

    private final List<BookSearchStrategy> strategies;

    public CompositeSearchStrategy(List<BookSearchStrategy> strategies) {
        if (strategies == null || strategies.isEmpty()) {
            throw new IllegalArgumentException("at least one strategy is required");
        }
        this.strategies = List.copyOf(strategies);
    }

    public static CompositeSearchStrategy allOf(BookSearchStrategy... strategies) {
        return new CompositeSearchStrategy(Arrays.asList(strategies));
    }

    @Override
    public boolean matches(Book book) {
        return strategies.stream().allMatch(strategy -> strategy.matches(book));
    }

    @Override
    public String describe() {
        return strategies.stream()
                .map(BookSearchStrategy::describe)
                .collect(Collectors.joining(" AND "));
    }
}
