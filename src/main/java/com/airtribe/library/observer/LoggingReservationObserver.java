package com.airtribe.library.observer;

import com.airtribe.library.model.Reservation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Writes the "your reserved book is ready" notice to the application log. */
public class LoggingReservationObserver implements ReservationObserver {

    private static final Logger log = LoggerFactory.getLogger(LoggingReservationObserver.class);

    @Override
    public void onReservationReady(Reservation reservation) {
        log.info("NOTIFICATION -> patron {} : reserved title '{}' (ISBN {}) is now available; "
                        + "reservation {} is ready for pickup",
                reservation.getPatronId(),
                reservation.getBook().getTitle(),
                reservation.getBook().getIsbn(),
                reservation.getReservationId());
    }
}
