package com.airtribe.library.service;

import com.airtribe.library.factory.LoanFactory;
import com.airtribe.library.observer.LoggingReservationObserver;
import com.airtribe.library.recommend.GenreAffinityRecommendationStrategy;
import com.airtribe.library.repository.BookRepository;
import com.airtribe.library.repository.BranchRepository;
import com.airtribe.library.repository.LoanRepository;
import com.airtribe.library.repository.PatronRepository;
import com.airtribe.library.repository.ReservationRepository;

/**
 * Composition root and facade.
 *
 * <p>It wires the repositories and services once and exposes them as a single
 * entry point, so a caller (the demo, a test, or a future REST layer) never has
 * to know how the pieces fit together. Every service can still be used on its
 * own with its own dependencies, which is what the unit tests do.</p>
 */
public class LibraryService {

    private final CatalogService catalog;
    private final PatronService patronService;
    private final ReservationService reservationService;
    private final LendingService lendingService;
    private final RecommendationService recommendationService;

    public LibraryService() {
        BookRepository books = new BookRepository();
        BranchRepository branches = new BranchRepository();
        PatronRepository patrons = new PatronRepository();
        LoanRepository loans = new LoanRepository();
        ReservationRepository reservationRepository = new ReservationRepository();

        this.catalog = new CatalogService(books, branches, loans);
        this.patronService = new PatronService(patrons);
        this.reservationService = new ReservationService(reservationRepository, books);
        this.reservationService.registerObserver(new LoggingReservationObserver());
        this.lendingService = new LendingService(books, patrons, loans, reservationService,
                new LoanFactory(LendingService.DEFAULT_LOAN_PERIOD_DAYS),
                java.time.Clock.systemDefaultZone());
        this.recommendationService = new RecommendationService(books, patrons,
                new GenreAffinityRecommendationStrategy());
    }

    public CatalogService catalog() {
        return catalog;
    }

    public PatronService patrons() {
        return patronService;
    }

    public ReservationService reservations() {
        return reservationService;
    }

    public LendingService lending() {
        return lendingService;
    }

    public RecommendationService recommendations() {
        return recommendationService;
    }
}
