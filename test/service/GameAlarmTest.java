package service;

import model.Booking;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** The game alarm (rings after 1 hour) and the booking signal on the table cards. */
class GameAlarmTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 2, 20, 15, 0);

    @Test
    void countdownGoesDownToZeroAfterOneHour() {
        assertEquals(3600, GameAlarm.secondsLeft(START, START, 60));
        assertEquals("Time left 00:42:10", GameAlarm.countdownText(START, START.plusMinutes(17).plusSeconds(50), 60));
        assertEquals(0, GameAlarm.secondsLeft(START, START.plusHours(1), 60));
        assertEquals("TIME UP (60 min)", GameAlarm.countdownText(START, START.plusHours(1), 60));
    }

    @Test
    void ringsExactlyWhenTheCountdownReachesZero() {
        assertFalse(GameAlarm.shouldRing(START, START.plusMinutes(59).plusSeconds(59), 60));
        assertTrue(GameAlarm.shouldRing(START, START.plusHours(1), 60));          // 21:15:00
        assertTrue(GameAlarm.shouldRing(START, START.plusHours(1).plusSeconds(90), 60));
    }

    @Test
    void doesNotRingForGamesThatRanOutLongAgo() {
        // for example the program was opened at 22:00: the game that ran out at 21:15 does not ring now
        assertFalse(GameAlarm.shouldRing(START, START.plusMinutes(105), 60));
    }

    @Test
    void zeroMinutesMeansNoAlarm() {
        assertFalse(GameAlarm.shouldRing(START, START.plusHours(3), 0));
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
