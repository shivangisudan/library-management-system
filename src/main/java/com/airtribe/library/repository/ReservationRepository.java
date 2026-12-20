package com.airtribe.library.repository;

import com.airtribe.library.model.Reservation;

import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory reservation queues, one FIFO queue per ISBN.
 *
 * <p>A {@link LinkedList} used as a {@link Deque} gives O(1) enqueue at the tail
 * and O(1) dequeue from the head, which is exactly the first-come-first-served
 * behaviour the brief asks for.</p>
 */
public class ReservationRepository {

    private final Map<String, Deque<Reservation>> queuesByIsbn = new LinkedHashMap<>();

    public Reservation add(Reservation reservation) {
        queuesByIsbn
                .computeIfAbsent(reservation.getBook().getIsbn(), isbn -> new LinkedList<>())
                .addLast(reservation);
        return reservation;
    }

    public Optional<Reservation> peekNext(String isbn) {
        Deque<Reservation> queue = queuesByIsbn.get(isbn);
        return queue == null ? Optional.empty() : Optional.ofNullable(queue.peekFirst());
    }

    public Optional<Reservation> removeNext(String isbn) {
        Deque<Reservation> queue = queuesByIsbn.get(isbn);
        return queue == null ? Optional.empty() : Optional.ofNullable(queue.pollFirst());
    }

    public List<Reservation> findByIsbn(String isbn) {
        Deque<Reservation> queue = queuesByIsbn.get(isbn);
        return queue == null ? List.of() : List.copyOf(queue);
    }

    public Optional<Reservation> findById(String reservationId) {
        return queuesByIsbn.values().stream()
                .flatMap(Deque::stream)
                .filter(reservation -> reservation.getReservationId().equals(reservationId))
                .findFirst();
    }

    public List<Reservation> findAll() {
        List<Reservation> all = new ArrayList<>();
        queuesByIsbn.values().forEach(all::addAll);
        return List.copyOf(all);
    }

    public boolean hasQueue(String isbn) {
        Deque<Reservation> queue = queuesByIsbn.get(isbn);
        return queue != null && !queue.isEmpty();
    }
}
