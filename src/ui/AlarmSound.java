package ui;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.awt.Toolkit;

/**
 * Plays an alarm sound again and again until stop() is called.
 * The sound is made by the program itself (no sound file is needed), on its own thread,
 * so the screen never freezes.
 *
 * Two sounds:
 *   BELL    - an old alarm clock: a metal bell hit 25 times a second ("brrrring"), then a short pause
 *   DIGITAL - a digital alarm clock: four fast high beeps, then a short pause
 */
public class AlarmSound {
    public enum Style { BELL, DIGITAL }

    /** The sound the counter plays. */
    public static Style style = Style.DIGITAL;

    static final int SAMPLE_RATE = 44100;
    static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
    private static int ringing;            // how many alarm windows are open right now
    private static Thread player;

    /** Starts the sound (or keeps it going if another alarm is already ringing). */
    public static synchronized void start() {
        ringing++;
        if (player != null) return;          // already playing
        player = new Thread(AlarmSound::playUntilStopped, "cue147-alarm-sound");
        player.setDaemon(true);
        player.start();
    }

    /** One alarm window was closed. The sound stops when no alarm window is left. */
    public static synchronized void stop() {
        if (ringing > 0) ringing--;
    }

    /** True while an alarm window is open. When none is left, the player thread says goodbye. */
    private static synchronized boolean isRinging() {
        if (ringing > 0) return true;
        player = null;
        return false;
    }

    private static void playUntilStopped() {
        byte[] sound = pattern(style);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
            line.open(FORMAT);
            line.start();
            while (isRinging()) line.write(sound, 0, sound.length);   // one pattern is about 1.5 seconds
            line.drain();
        } catch (Exception e) {
            // no sound card or speaker: use the simple system beep instead
            while (isRinging()) {
                Toolkit.getDefaultToolkit().beep();
                try { Thread.sleep(700); } catch (InterruptedException ie) { return; }
            }
        }
    }

    /** One round of the alarm (16-bit samples, little-endian). Played again and again. */
    static byte[] pattern(Style s) {
        double[] wave = s == Style.BELL ? bell() : digital();
        byte[] data = new byte[wave.length * 2];
        for (int i = 0; i < wave.length; i++) {
            double v = Math.tanh(wave[i] * 1.6) * 0.95;          // makes it loud but never "cracks"
            short value = (short) (v * Short.MAX_VALUE);
            data[2 * i] = (byte) value;
            data[2 * i + 1] = (byte) (value >> 8);
        }
        return data;
    }

    /** Alarm-clock bell: 1.1 s of fast bell hits, 0.4 s quiet. */
    private static double[] bell() {
        double[] w = new double[seconds(1.5)];
        int ringEnd = seconds(1.1);
        double hitEvery = 1.0 / 25;                               // the hammer hits the bell 25 times a second
        for (int i = 0; i < ringEnd; i++) {
            double t = (double) i / SAMPLE_RATE;
            double sinceHit = t % hitEvery;
            double hit = Math.exp(-sinceHit / 0.012);                 // each hit fades quickly
            double metal = Math.sin(2 * Math.PI * 1480 * t)           // a bell has several tones at once
                    + 0.6 * Math.sin(2 * Math.PI * 2220 * t)
                    + 0.35 * Math.sin(2 * Math.PI * 3530 * t);
            w[i] = 0.55 * hit * metal * fade(i, ringEnd);
        }
        return w;
    }

    /** Digital alarm clock: beep-beep-beep-beep (high and sharp), 0.5 s quiet. */
    private static double[] digital() {
        double[] w = new double[seconds(1.1)];
        int beep = seconds(0.09), gap = seconds(0.06);
        for (int b = 0; b < 4; b++) {
            int from = b * (beep + gap);
            for (int i = 0; i < beep; i++) {
                double t = (double) i / SAMPLE_RATE;
                // a square-like wave sounds like a real buzzer (a pure sine wave sounds soft)
                double tone = Math.sin(2 * Math.PI * 2000 * t) + Math.sin(2 * Math.PI * 6000 * t) / 3;
                w[from + i] = 0.8 * tone * fade(i, beep);
            }
        }
        return w;
    }

    /** Softens the first and last 3 ms of a sound, so it does not click. */
    private static double fade(int i, int length) {
        int edge = seconds(0.003);
        if (i < edge) return (double) i / edge;
        if (i > length - edge) return Math.max(0, (double) (length - i) / edge);
        return 1;
    }

    private static int seconds(double s) { return (int) (s * SAMPLE_RATE); }
}
