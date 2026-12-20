package com.airtribe.library.util;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Produces readable, monotonically increasing identifiers such as
 * {@code loan-17}. One generator per entity type keeps ids easy to follow in
 * logs and in the demo output.
 */
public class IdGenerator {

    private final String prefix;
    private final AtomicLong counter = new AtomicLong();

    public IdGenerator(String prefix) {
        this.prefix = prefix;
    }

    public String next() {
        return prefix + "-" + counter.incrementAndGet();
    }
}
