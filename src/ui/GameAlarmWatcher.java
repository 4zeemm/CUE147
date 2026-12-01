package ui;

import dao.SessionDAO;
import model.GameSession;
import service.GameAlarm;
import service.SessionService;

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
 * Rings the alarm when the timer that the staff set for a game reaches zero.
 * It works on every screen, not only on Tables: MainFrame's clock calls check() every second
 * and reload() every 15 seconds (the running games are read in the background).
 */
public class GameAlarmWatcher {
    private final MainFrame frame;
    private final SessionDAO sessionDAO = new SessionDAO();
    private final SessionService sessionService = new SessionService();
    private volatile List<GameSession> running = new ArrayList<>();
    /** Timers that already rang. The end time is part of the key, so a new timer rings again. */
    private final Set<String> rung = new HashSet<>();

    public GameAlarmWatcher(MainFrame frame) { this.frame = frame; }

    /** Test programs switch the alarm off with -Dcue147.noAlarm=true (so no sound and no pop-ups during tests). */
    public static boolean isSwitchedOff() {
        return Boolean.getBoolean("cue147.noAlarm");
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
        LocalDateTime now = LocalDateTime.now();
        for (GameSession s : running) {
            if (s.getTimerEndsAt() == null) continue;      // no timer for this game
            String key = s.getId() + "@" + s.getTimerEndsAt();
            if (!rung.contains(key) && GameAlarm.shouldRing(s.getTimerEndsAt(), now)) {
                rung.add(key);
                ring(s);
            }
        }
    }

    /** Plays the sound and shows a window that stays on top until the staff press OK (or set a new timer). */
    private void ring(GameSession s) {
        AlarmSound.start();
        JDialog dialog = new JDialog(frame, "Time is up - " + s.getTableName(), false);
        dialog.setAlwaysOnTop(true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel box = new JPanel(new BorderLayout(0, 14));
        box.setBackground(Theme.PANEL);
        box.setBorder(new EmptyBorder(22, 28, 18, 28));
        JLabel title = Theme.label(s.getTableName() + ": time is up!", Theme.TITLE, Theme.RED);
        JLabel text = Theme.label("<html>Player: <b>" + s.getCustomerName() + "</b><br>Game started at "
                + s.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm")) + "</html>", Theme.BODY, Theme.TEXT);
        box.add(title, BorderLayout.NORTH);
        box.add(text, BorderLayout.CENTER);
        RoundButton ok = Theme.button("OK - stop the alarm", Theme.GREEN, e -> dialog.dispose());
        ok.setName("stopAlarm");
        // the player wants to play on: stop the alarm and choose the next timer
        RoundButton more = Theme.button("Set new timer", Theme.AMBER, e -> {
            dialog.dispose();
            JComboBox<String> timerBox = TimerChooser.combo();
            int answer = JOptionPane.showConfirmDialog(frame, new Object[]{"New timer for " + s.getTableName()
                    + " (" + s.getCustomerName() + "), counted from now:", timerBox}, "Set Timer",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) return;
            try {
                sessionService.setTimer(s.getId(), TimerChooser.minutesOf(timerBox));
                reload();
                frame.refreshCurrent();
            } catch (Exception ex) {
                Theme.error(frame, ex.getMessage());
            }
        });
        JPanel row = Theme.panel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        row.add(more);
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
