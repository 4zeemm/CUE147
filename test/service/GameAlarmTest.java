package service;

import model.Booking;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** The game timer that the staff set (alarm) and the booking signal on the table cards. */
class GameAlarmTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 2, 20, 15, 0);

    @Test
    void timerChoicesHaveFriendlyNames() {
        assertEquals("No timer", GameAlarm.label(0));
        assertEquals("30 min", GameAlarm.label(30));
        assertEquals("1 hour", GameAlarm.label(60));
        assertEquals("1 h 30 min", GameAlarm.label(90));
        assertEquals("2 hours", GameAlarm.label(120));
        assertEquals(0, GameAlarm.CHOICES[0], "the first choice (the default) is No timer");
    }

    @Test
    void noTimerMeansNoAlarm() {
        assertNull(GameAlarm.endsAt(NOW, 0));
        assertFalse(GameAlarm.shouldRing(null, NOW));
        assertEquals("No timer", GameAlarm.countdownText(null, NOW));
    }

    @Test
    void timerCountsDownFromWhenItWasSet() {
        LocalDateTime ends = GameAlarm.endsAt(NOW.plusNanos(500), 60);   // the part of a second is cut off
        assertEquals(NOW.plusHours(1), ends);
        assertEquals("Timer 00:42:10", GameAlarm.countdownText(ends, NOW.plusMinutes(17).plusSeconds(50)));
        assertEquals("TIME UP", GameAlarm.countdownText(ends, NOW.plusHours(1)));
    }

    @Test
    void ringsExactlyWhenTheTimerReachesZero() {
        LocalDateTime ends = GameAlarm.endsAt(NOW, 45);
        assertFalse(GameAlarm.shouldRing(ends, NOW.plusMinutes(44).plusSeconds(59)));
        assertTrue(GameAlarm.shouldRing(ends, NOW.plusMinutes(45)));
        assertTrue(GameAlarm.shouldRing(ends, NOW.plusMinutes(46)));
    }

    @Test
    void doesNotRingForTimersThatEndedLongAgo() {
        // for example the program was opened at 22:00: a timer that ended at 21:15 does not ring now
        assertFalse(GameAlarm.shouldRing(GameAlarm.endsAt(NOW, 60), NOW.plusMinutes(105)));
    }

    private static Booking bookingAt(int hour, int minute) {
        return new Booking(1, 7, "Rahul", 2, "Pool Table 1", LocalDate.of(2026, 12, 2), LocalTime.of(hour, minute),
                new BigDecimal("1.0"), "PHONE", "CONFIRMED");
    }

    @Test
    void bookingSignalStartsThirtyMinutesBefore() {
        Booking nine = bookingAt(21, 0);
        LocalDate day = LocalDate.of(2026, 12, 2);
        assertEquals(BookingSignal.Level.LATER, BookingSignal.levelFor(nine, day.atTime(20, 29, 59)));
        assertEquals(BookingSignal.Level.SOON, BookingSignal.levelFor(nine, day.atTime(20, 30)));
        assertEquals(BookingSignal.Level.SOON, BookingSignal.levelFor(nine, day.atTime(20, 59, 59)));
        assertEquals(BookingSignal.Level.NOW, BookingSignal.levelFor(nine, day.atTime(21, 0)));
    }

    @Test
    void bookingTextOnTheCard() {
        Booking nine = bookingAt(21, 0);
        LocalDate day = LocalDate.of(2026, 12, 2);
        assertEquals("Booked 21:00 - Rahul", BookingSignal.text(nine, day.atTime(18, 0)));
        assertEquals("BOOKED 21:00 - Rahul - in 25 min", BookingSignal.text(nine, day.atTime(20, 35)));
        assertEquals("BOOKED 21:00 - Rahul - in 1 min", BookingSignal.text(nine, day.atTime(20, 59, 30)));
        assertEquals("BOOKED NOW (21:00) - Rahul", BookingSignal.text(nine, day.atTime(21, 10)));
    }
}
