package com.airtribe.library.service;

import com.airtribe.library.exception.BookNotFoundException;
import com.airtribe.library.exception.DuplicateReservationException;
import com.airtribe.library.exception.InvalidOperationException;
import com.airtribe.library.exception.ReservationNotFoundException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.Reservation;
import com.airtribe.library.observer.ReservationObserver;
import com.airtribe.library.repository.BookRepository;
import com.airtribe.library.repository.ReservationRepository;
import com.airtribe.library.util.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Reservation queue for titles that are fully lent out.
 *
 * <p>Two states matter here. {@code WAITING} reservations sit in a FIFO queue
 * per ISBN. When a copy comes back the head of the queue is taken off the queue,
 * marked {@code READY} and announced to every registered
 * {@link ReservationObserver}; the copy is then held for that patron until they
 * borrow it or the reservation is cancelled.</p>
 *
 * <p>The service is the publisher in an observer relationship: it owns the
 * queue and announces "ready" events, while each delivery channel (a log line
 * today, email or push later) is an observer that can be added or removed at
 * runtime.</p>
 */
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final ReservationRepository reservations;
    private final BookRepository books;
    private final List<ReservationObserver> observers = new CopyOnWriteArrayList<>();
    private final List<Reservation> readyReservations = new ArrayList<>();
    private final IdGenerator reservationIds = new IdGenerator("res");
    private final Clock clock;

    public ReservationService(ReservationRepository reservations, BookRepository books) {
        this(reservations, books, Clock.systemDefaultZone());
    }

    public ReservationService(ReservationRepository reservations, BookRepository books, Clock clock) {
        this.reservations = Objects.requireNonNull(reservations, "reservations");
        this.books = Objects.requireNonNull(books, "books");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void registerObserver(ReservationObserver observer) {
        observers.add(Objects.requireNonNull(observer, "observer"));
        log.info("Registered reservation observer {}", observer.getClass().getSimpleName());
    }

    public void removeObserver(ReservationObserver observer) {
        observers.remove(observer);
    }

    /**
     * Queues a reservation for a title that has no available copy.
     *
     * @throws BookNotFoundException          if the title is unknown
     * @throws InvalidOperationException      if a copy is available (borrow it instead)
     * @throws DuplicateReservationException  if the patron already waits for this title
     */
    public Reservation reserve(String isbn, String patronId) {
        Book book = books.findByIsbn(isbn)
                .orElseThrow(() -> new BookNotFoundException("no book with ISBN " + isbn));
        if (books.availableCount(isbn) > 0) {
            throw new InvalidOperationException(
                    "'" + book.getTitle() + "' is available; borrow it instead of reserving");
        }
        boolean duplicate = reservations.findByIsbn(isbn).stream()
                .anyMatch(reservation -> reservation.getPatronId().equals(patronId))
                || readyReservations.stream()
                .anyMatch(reservation -> reservation.getBook().getIsbn().equals(isbn)
                        && reservation.getPatronId().equals(patronId));
        if (duplicate) {
            throw new DuplicateReservationException(
                    "patron " + patronId + " already has a reservation for ISBN " + isbn);
        }
        Reservation reservation = new Reservation(reservationIds.next(), book, patronId, LocalDate.now(clock));
        reservations.add(reservation);
        log.info("Reservation {} queued for patron {} on '{}' (queue position {})",
                reservation.getReservationId(), patronId, book.getTitle(),
                reservations.findByIsbn(isbn).size());
        return reservation;
    }

    /**
     * Called by the lending service when a copy comes back. The head of the
     * queue, if any, is marked ready and the observers are told.
     */
    public void handleReturn(String isbn) {
        if (readyReservations.stream().anyMatch(r -> r.getBook().getIsbn().equals(isbn))) {
            // A copy is already being held for somebody: do not announce again.
            return;
        }
        Optional<Reservation> next = reservations.removeNext(isbn);
        if (next.isEmpty()) {
            return;
        }
        Reservation reservation = next.get();
        reservation.markReady();
        readyReservations.add(reservation);
        log.info("Reservation {} for patron {} is ready (ISBN {})",
                reservation.getReservationId(), reservation.getPatronId(), isbn);
        observers.forEach(observer -> observer.onReservationReady(reservation));
    }

    /** The reservation currently holding a copy for this title, if any. */
    public Optional<Reservation> readyReservationFor(String isbn) {
        return readyReservations.stream()
                .filter(reservation -> reservation.getBook().getIsbn().equals(isbn))
                .findFirst();
    }

    public Optional<Reservation> nextInLine(String isbn) {
        return reservations.peekNext(isbn);
    }

    public boolean hasQueue(String isbn) {
        return reservations.hasQueue(isbn);
    }

    public void cancel(String reservationId) {
        Optional<Reservation> queued = reservations.findById(reservationId);
        Reservation reservation = queued
                .or(() -> readyReservations.stream()
                        .filter(ready -> ready.getReservationId().equals(reservationId))
                        .findFirst())
                .orElseThrow(() -> new ReservationNotFoundException("no reservation with id " + reservationId));
        if (reservation.getStatus() == Reservation.Status.FULFILLED
                || reservation.getStatus() == Reservation.Status.CANCELLED) {
            throw new InvalidOperationException("reservation " + reservationId + " is already closed");
        }
        reservation.cancel();
        readyReservations.remove(reservation);
        log.info("Reservation {} cancelled", reservationId);
    }

    /**
     * Marks a ready reservation as used once the patron has actually borrowed
     * the copy that was held for them.
     */
    public void fulfil(String isbn, String patronId) {
        readyReservations.stream()
                .filter(reservation -> reservation.getBook().getIsbn().equals(isbn))
                .filter(reservation -> reservation.getPatronId().equals(patronId))
                .findFirst()
                .ifPresent(reservation -> {
                    reservation.markFulfilled();
                    readyReservations.remove(reservation);
                    log.info("Reservation {} fulfilled by patron {}",
                            reservation.getReservationId(), patronId);
                });
    }

    public List<Reservation> reservationsFor(String isbn) {
        return reservations.findByIsbn(isbn);
    }

    public List<Reservation> readyReservations() {
        return List.copyOf(readyReservations);
    }

    public List<Reservation> allReservations() {
        List<Reservation> all = new ArrayList<>(reservations.findAll());
        all.addAll(readyReservations);
        return List.copyOf(all);
    }
}
