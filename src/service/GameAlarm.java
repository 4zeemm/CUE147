package service;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * The game alarm rules (no Swing, no database, so they are easy to test).
 * Every game gets a countdown that starts when the game starts. When it reaches zero, the counter rings.
 * Example with a 60-minute alarm: a game that started at 20:15 rings at 21:15.
 */
public final class GameAlarm {
    /** The owner can change the minutes in Settings > Billing Rules. 0 means the alarm is off. */
    public static final int DEFAULT_MINUTES = 60;
    /**
     * The alarm rings only in the first 2 minutes after the countdown reached zero.
     * So a program that is opened later does not ring for games that ran out long ago.
     */
    public static final int RING_WINDOW_SECONDS = 120;

    private GameAlarm() { }

    /** Seconds until the alarm (negative once the time is up). */
    public static long secondsLeft(LocalDateTime start, LocalDateTime now, int minutes) {
        return minutes * 60L - Duration.between(start, now).getSeconds();
    }

    /** True when the countdown has just reached zero and the alarm should ring. */
    public static boolean shouldRing(LocalDateTime start, LocalDateTime now, int minutes) {
        if (minutes <= 0) return false;
        long left = secondsLeft(start, now, minutes);
        return left <= 0 && left > -RING_WINDOW_SECONDS;
    }

    /** What the table card shows: "Time left 00:42:10", or "TIME UP" once it reached zero. */
    public static String countdownText(LocalDateTime start, LocalDateTime now, int minutes) {
        long left = secondsLeft(start, now, minutes);
        if (left <= 0) return "TIME UP (" + minutes + " min)";
        return String.format("Time left %02d:%02d:%02d", left / 3600, (left % 3600) / 60, left % 60);
    }
}
