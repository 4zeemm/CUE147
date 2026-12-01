package service;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * The game timer rules (no Swing, no database, so they are easy to test).
 * The staff choose a timer for a game (for example 1 hour) when they start it, or later with the Timer button.
 * The timer is stored as the moment it ends; at that moment the counter rings.
 */
public final class GameAlarm {
    /** The choices in the Timer list, in minutes (0 = no timer). */
    public static final int[] CHOICES = {0, 15, 30, 45, 60, 90, 120, 150, 180};
    /**
     * The alarm rings only in the first 2 minutes after the timer reached zero.
     * So a program that is opened later does not ring for timers that ended long ago.
     */
    public static final int RING_WINDOW_SECONDS = 120;

    private GameAlarm() { }

    /** "No timer", "15 min", "1 hour", "1 h 30 min", "2 hours". */
    public static String label(int minutes) {
        if (minutes <= 0) return "No timer";
        if (minutes < 60) return minutes + " min";
        int hours = minutes / 60, rest = minutes % 60;
        String h = hours == 1 ? "1 hour" : hours + " hours";
        return rest == 0 ? h : hours + " h " + rest + " min";
    }

    /** When a timer of this many minutes set now ends (null = no timer). Whole seconds, like MySQL DATETIME. */
    public static LocalDateTime endsAt(LocalDateTime now, int minutes) {
        return minutes <= 0 ? null : now.withNano(0).plusMinutes(minutes);
    }

    /** Seconds until the timer ends (negative once the time is up). */
    public static long secondsLeft(LocalDateTime endsAt, LocalDateTime now) {
        return Duration.between(now, endsAt).getSeconds();
    }

    /** True when the timer has just reached zero and the alarm should ring. */
    public static boolean shouldRing(LocalDateTime endsAt, LocalDateTime now) {
        if (endsAt == null) return false;
        long left = secondsLeft(endsAt, now);
        return left <= 0 && left > -RING_WINDOW_SECONDS;
    }

    /** What the table card shows: "No timer", "Timer 00:42:10" or "TIME UP". */
    public static String countdownText(LocalDateTime endsAt, LocalDateTime now) {
        if (endsAt == null) return "No timer";
        long left = secondsLeft(endsAt, now);
        if (left <= 0) return "TIME UP";
        return String.format("Timer %02d:%02d:%02d", left / 3600, (left % 3600) / 60, left % 60);
    }
}
