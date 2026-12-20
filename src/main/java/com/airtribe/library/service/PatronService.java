package com.airtribe.library.service;

import com.airtribe.library.exception.DuplicatePatronException;
import com.airtribe.library.exception.PatronNotFoundException;
import com.airtribe.library.model.Patron;
import com.airtribe.library.repository.PatronRepository;
import com.airtribe.library.util.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/** Patron management: registration, detail updates and lookup. */
public class PatronService {

    private static final Logger log = LoggerFactory.getLogger(PatronService.class);

    private final PatronRepository patrons;
    private final IdGenerator patronIds = new IdGenerator("patron");

    public PatronService(PatronRepository patrons) {
        this.patrons = Objects.requireNonNull(patrons, "patrons");
    }

    public Patron registerPatron(String name, String email) {
        return registerPatron(name, email, Patron.DEFAULT_MAX_LOANS);
    }

    public Patron registerPatron(String name, String email, int maxLoans) {
        if (patrons.existsByEmail(email)) {
            throw new DuplicatePatronException("a patron with email " + email + " already exists");
        }
        Patron patron = new Patron(patronIds.next(), name, email, maxLoans);
        patrons.save(patron);
        log.info("Registered patron {} ('{}', {})", patron.getPatronId(), patron.getName(), patron.getEmail());
        return patron;
    }

    /** Updates a patron's name and email. The email must stay unique. */
    public Patron updatePatron(String patronId, String name, String email) {
        Patron patron = getPatron(patronId);
        patrons.findByEmail(email)
                .filter(existing -> !existing.getPatronId().equals(patronId))
                .ifPresent(existing -> {
                    throw new DuplicatePatronException("a patron with email " + email + " already exists");
                });
        patron.updateDetails(name, email);
        log.info("Updated patron {} to '{}' ({})", patronId, patron.getName(), patron.getEmail());
        return patron;
    }

    public Patron getPatron(String patronId) {
        return patrons.findById(patronId)
                .orElseThrow(() -> new PatronNotFoundException("no patron with id " + patronId));
    }

    public List<Patron> listPatrons() {
        return patrons.findAll();
    }
}
