package ui;

import dao.SessionDAO;
import model.GameSession;
import service.GameAlarm;
import util.AppSettings;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Rings the alarm when a game has run for the alarm time (normally 1 hour).
 * It works on every screen, not only on Tables: MainFrame's clock calls check() every second
 * and reload() every 15 seconds (the running games are read in the background).
 */
public class GameAlarmWatcher {
    private final JFrame frame;
    private final SessionDAO sessionDAO = new SessionDAO();
    private volatile List<GameSession> running = new ArrayList<>();
    /** Games that already rang. The start time is part of the key, so "Adjust Start Time" gives a new alarm. */
    private final Set<String> rung = new HashSet<>();

    public GameAlarmWatcher(JFrame frame) { this.frame = frame; }

    /** Test programs switch the alarm off with -Dcue147.noAlarm=true (so no sound and no pop-ups during tests). */
    public static boolean isSwitchedOff() {
        return Boolean.getBoolean("cue147.noAlarm") || AppSettings.getGameAlarmMinutes() <= 0;
    }

    /** Reads the running games on a background thread. */
    public void reload() {
        if (isSwitchedOff()) return;
        Thread t = new Thread(() -> {
            try {
                running = sessionDAO.findActive();
            } catch (Exception e) {
                // the next reload tries again
            }
        }, "cue147-alarm-reload");
        t.setDaemon(true);
        t.start();
    }

    /** Called every second on the Swing thread. */
    public void check() {
        if (isSwitchedOff()) return;
        int minutes = AppSettings.getGameAlarmMinutes();
        LocalDateTime now = LocalDateTime.now();
        for (GameSession s : running) {
            String key = s.getId() + "@" + s.getStartTime();
            if (!rung.contains(key) && GameAlarm.shouldRing(s.getStartTime(), now, minutes)) {
                rung.add(key);
                ring(s, minutes);
            }
        }
    }

    /** Plays the sound and shows a window that stays on top until the staff press OK. */
    private void ring(GameSession s, int minutes) {
        AlarmSound.start();
        JDialog dialog = new JDialog(frame, "Time is up - " + s.getTableName(), false);
        dialog.setAlwaysOnTop(true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel box = new JPanel(new BorderLayout(0, 14));
        box.setBackground(Theme.PANEL);
        box.setBorder(new EmptyBorder(22, 28, 18, 28));
        JLabel title = Theme.label(s.getTableName() + ": " + minutes + " minutes are up!", Theme.TITLE, Theme.RED);
        JLabel text = Theme.label("<html>Player: <b>" + s.getCustomerName() + "</b><br>Started at "
                + s.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm")) + "</html>", Theme.BODY, Theme.TEXT);
        box.add(title, BorderLayout.NORTH);
        box.add(text, BorderLayout.CENTER);
        RoundButton ok = Theme.button("OK - stop the alarm", Theme.GREEN, e -> dialog.dispose());
        ok.setName("stopAlarm");
        JPanel row = Theme.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        row.add(ok);
        box.add(row, BorderLayout.SOUTH);
        dialog.setContentPane(box);

        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { AlarmSound.stop(); }
        });
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
        ok.requestFocusInWindow();
        dialog.toFront();
    }
}
