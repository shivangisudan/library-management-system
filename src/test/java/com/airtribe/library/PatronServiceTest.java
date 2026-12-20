package com.airtribe.library;

import com.airtribe.library.exception.DuplicatePatronException;
import com.airtribe.library.exception.PatronNotFoundException;
import com.airtribe.library.model.Patron;
import com.airtribe.library.support.TestLibrary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Patrons: registration and updates")
class PatronServiceTest {

    private TestLibrary library;

    @BeforeEach
    void setUp() {
        library = new TestLibrary();
    }

    @Test
    @DisplayName("a new patron gets an id, the default limit and an empty history")
    void registerPatron() {
        Patron patron = library.patronService.registerPatron("Asha Menon", "asha@example.com");

        assertEquals("patron-1", patron.getPatronId());
        assertEquals(Patron.DEFAULT_MAX_LOANS, patron.getMaxLoans());
        assertEquals(0, patron.getBorrowingHistory().size());
    }

    @Test
    @DisplayName("the same email cannot register twice, whatever the case")
    void duplicateEmailIsRejected() {
        library.patronService.registerPatron("Asha Menon", "asha@example.com");

        assertThrows(DuplicatePatronException.class,
                () -> library.patronService.registerPatron("Someone Else", "ASHA@example.com"));
    }

    @Test
    @DisplayName("a patron's details can be updated")
    void updatePatronDetails() {
        Patron patron = library.patronService.registerPatron("Asha Menon", "asha@example.com");

        library.patronService.updatePatron(patron.getPatronId(), "Asha M. Menon", "asha.m@example.com");

        assertEquals("Asha M. Menon", patron.getName());
        assertEquals("asha.m@example.com", patron.getEmail());
    }

    @Test
    @DisplayName("an update cannot steal another patron's email")
    void updateToExistingEmailIsRejected() {
        library.patronService.registerPatron("Asha Menon", "asha@example.com");
        Patron rahul = library.patronService.registerPatron("Rahul Iyer", "rahul@example.com");

        assertThrows(DuplicatePatronException.class,
                () -> library.patronService.updatePatron(rahul.getPatronId(), "Rahul", "asha@example.com"));
    }

    @Test
    @DisplayName("an unknown patron id is reported clearly")
    void unknownPatronIsReported() {
        assertThrows(PatronNotFoundException.class, () -> library.patronService.getPatron("patron-42"));
    }

    @Test
    @DisplayName("a borrowing limit below one is rejected")
    void invalidLimitIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> library.patronService.registerPatron("Asha", "asha@example.com", 0));
    }
}
