package ui;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.awt.Toolkit;

/**
 * Plays a loud "beep-beep-beep" again and again until stop() is called.
 * The sound is made by the program itself (a sine wave), so no sound file is needed.
 * It plays on its own thread, so the screen never freezes.
 */
public class AlarmSound {
    private static final int SAMPLE_RATE = 44100;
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
        byte[] beep = tone(1000, 180);       // 1000 Hz for 0.18 seconds
        byte[] gap = new byte[SAMPLE_RATE * 2 * 120 / 1000];      // 0.12 seconds of silence
        byte[] pause = new byte[SAMPLE_RATE * 2 * 600 / 1000];    // 0.6 seconds of silence
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
            line.start();
            while (isRinging()) {
                for (int i = 0; i < 3; i++) {        // beep-beep-beep, then a short pause
                    line.write(beep, 0, beep.length);
                    line.write(gap, 0, gap.length);
                }
                line.write(pause, 0, pause.length);
            }
            line.drain();
        } catch (Exception e) {
            // no sound card or speaker: use the simple system beep instead
            while (isRinging()) {
                Toolkit.getDefaultToolkit().beep();
                try { Thread.sleep(700); } catch (InterruptedException ie) { return; }
            }
        }
    }

    /** A sine wave: 16-bit samples, little-endian, at 80% volume. */
    private static byte[] tone(int hertz, int millis) {
        int samples = SAMPLE_RATE * millis / 1000;
        byte[] data = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            short value = (short) (Math.sin(2 * Math.PI * hertz * i / SAMPLE_RATE) * 0.8 * Short.MAX_VALUE);
            data[2 * i] = (byte) value;
            data[2 * i + 1] = (byte) (value >> 8);
        }
        return data;
    }
}
