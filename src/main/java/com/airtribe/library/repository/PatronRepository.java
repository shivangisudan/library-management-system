package com.airtribe.library.repository;

import com.airtribe.library.model.Patron;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** In-memory store for library members. Email addresses are unique. */
public class PatronRepository {

    private final Map<String, Patron> patronsById = new LinkedHashMap<>();

    public Patron save(Patron patron) {
        patronsById.put(patron.getPatronId(), patron);
        return patron;
    }

    public Optional<Patron> findById(String patronId) {
        return Optional.ofNullable(patronsById.get(patronId));
    }

    public Optional<Patron> findByEmail(String email) {
        return patronsById.values().stream()
                .filter(patron -> patron.getEmail().equalsIgnoreCase(email))
                .findFirst();
    }

    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }

    public List<Patron> findAll() {
        return List.copyOf(patronsById.values());
    }
}
