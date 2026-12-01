package ui;

import service.GameAlarm;

import javax.swing.*;

/** The "Timer" dropdown used in Start Game, on the Timer button and in the alarm window. */
public final class TimerChooser {
    private TimerChooser() { }

    /** A dropdown with No timer, 15 min, 30 min, ... 3 hours. "No timer" is selected. */
    public static JComboBox<String> combo() {
        String[] labels = new String[GameAlarm.CHOICES.length];
        for (int i = 0; i < labels.length; i++) labels[i] = GameAlarm.label(GameAlarm.CHOICES[i]);
        JComboBox<String> box = Theme.combo(labels);
        box.setName("timer");
        box.setSelectedIndex(0);
        return box;
    }

    /** The minutes chosen in a dropdown made by combo() (0 = no timer). */
    public static int minutesOf(JComboBox<String> box) {
        int i = box.getSelectedIndex();
        return i < 0 ? 0 : GameAlarm.CHOICES[i];
    }
}
