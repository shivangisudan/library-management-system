package com.airtribe.library.support;

import com.airtribe.library.factory.BookFactory;
import com.airtribe.library.factory.LoanFactory;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.Branch;
import com.airtribe.library.observer.InMemoryReservationObserver;
import com.airtribe.library.recommend.RecommendationStrategy;
import com.airtribe.library.repository.BookRepository;
import com.airtribe.library.repository.BranchRepository;
import com.airtribe.library.repository.LoanRepository;
import com.airtribe.library.repository.PatronRepository;
import com.airtribe.library.repository.ReservationRepository;
import com.airtribe.library.service.CatalogService;
import com.airtribe.library.service.LendingService;
import com.airtribe.library.service.PatronService;
import com.airtribe.library.service.RecommendationService;
import com.airtribe.library.service.ReservationService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Small fixture that wires the real repositories and services with a fixed
 * clock, so every test starts from an empty library and runs on a known date.
 */
public class TestLibrary {

    public static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    public static final int LOAN_DAYS = 14;

    private final BookRepository books = new BookRepository();
    private final BranchRepository branches = new BranchRepository();
    private final PatronRepository patrons = new PatronRepository();
    private final LoanRepository loans = new LoanRepository();
    private final ReservationRepository reservationRepository = new ReservationRepository();

    public final CatalogService catalog = new CatalogService(books, branches, loans);
    public final PatronService patronService = new PatronService(patrons);
    public final ReservationService reservations = new ReservationService(reservationRepository, books, CLOCK);
    public final LendingService lending = new LendingService(books, patrons, loans, reservations,
            new LoanFactory(LOAN_DAYS), CLOCK);
    public final InMemoryReservationObserver observer = new InMemoryReservationObserver();

    public TestLibrary() {
        reservations.registerObserver(observer);
    }

    public RecommendationService recommendationService(RecommendationStrategy strategy) {
        return new RecommendationService(books, patrons, strategy);
    }

    public RecommendationService recommendationService() {
        return new RecommendationService(books, patrons);
    }

    public Branch addBranch(String name) {
        return catalog.addBranch(name);
    }

    public Book addBook(String isbn, String title, String author, int year, String genre, String branchId, int copies) {
        Book book = BookFactory.createBook(isbn, title, author, year, genre);
        catalog.addBook(book, branchId, copies);
        return book;
    }

    public Book addBook(String isbn, String title, String author, int year, String genre, String branchId) {
        return addBook(isbn, title, author, year, genre, branchId, 1);
    }

    public LendingService lendingAt(Clock clock) {
        return new LendingService(books, patrons, loans, reservations,
                new LoanFactory(LOAN_DAYS), clock);
    }

    public PatronRepository patronRepository() {
        return patrons;
    }

    public BookRepository books() {
        return books;
    }

    public LoanRepository loans() {
        return loans;
    }
}
