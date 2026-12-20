package com.airtribe.library.observer;

import com.airtribe.library.model.Reservation;

import java.util.ArrayList;
import java.util.List;

/**
 * Records notifications instead of sending them. Used by tests to assert that
 * the right patron was told about the right title, and handy as a stand-in for
 * an inbox in a demo.
 */
public class InMemoryReservationObserver implements ReservationObserver {

    private final List<String> messages = new ArrayList<>();
    private final List<Reservation> reservations = new ArrayList<>();

    @Override
    public void onReservationReady(Reservation reservation) {
        reservations.add(reservation);
        messages.add("patron=%s isbn=%s title=%s".formatted(
                reservation.getPatronId(),
                reservation.getBook().getIsbn(),
                reservation.getBook().getTitle()));
    }

    public List<String> getMessages() {
        return List.copyOf(messages);
    }

    public List<Reservation> getReservations() {
        return List.copyOf(reservations);
    }

    public int count() {
        return messages.size();
    }
}
