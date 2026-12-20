package com.airtribe.library.observer;

import com.airtribe.library.model.Reservation;

/**
 * Observer notified when a reserved title becomes available.
 *
 * <p>The reservation service knows nothing about email, SMS or an in-app inbox;
 * it only publishes the event. Whatever channel is added later is a new
 * implementation of this interface.</p>
 */
public interface ReservationObserver {

    void onReservationReady(Reservation reservation);
}
