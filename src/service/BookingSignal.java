package service;

import model.Booking;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * What a table card shows about its next booking today (no Swing, no database, so it is easy to test).
 *   LATER - booked later today                 ("Booked 21:00 - Rahul")
 *   SOON  - the booking starts within 30 min   (the card flashes amber: get the table ready)
 *   NOW   - the booking time has started       (the card turns red)
 */
public final class BookingSignal {
    /** The warning starts this many minutes before the booking (9:00 booking -> warning from 8:30). */
    public static final int WARNING_MINUTES = 30;

    public enum Level { LATER, SOON, NOW }

    private BookingSignal() { }

    public static Level levelFor(Booking b, LocalDateTime now) {
        LocalDateTime start = b.getDate().atTime(b.getTime());
        if (!now.isBefore(start)) return Level.NOW;
        if (Duration.between(now, start).getSeconds() <= WARNING_MINUTES * 60L) return Level.SOON;
        return Level.LATER;
    }

    /** The text on the table card. */
    public static String text(Booking b, LocalDateTime now) {
        String time = String.format("%02d:%02d", b.getTime().getHour(), b.getTime().getMinute());
        switch (levelFor(b, now)) {
            case NOW:
                return "BOOKED NOW (" + time + ") - " + b.getCustomerName();
            case SOON:
                long minutes = (Duration.between(now, b.getDate().atTime(b.getTime())).getSeconds() + 59) / 60;
                return "BOOKED " + time + " - " + b.getCustomerName() + " - in " + minutes + " min";
            default:
                return "Booked " + time + " - " + b.getCustomerName();
        }
    }
}
