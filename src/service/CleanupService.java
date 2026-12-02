package service;

import dao.CleanupDAO;
import exception.BusinessException;
import exception.ClubException;
import model.Bill;
import model.User;
import util.AppLogger;
import util.Validator;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Owner only: deleting bills and starting fresh (for example after the demo, before the club opens).
 * "Start fresh" always makes a backup first, so a mistake can be undone with Restore.
 */
public class CleanupService {
    private final CleanupDAO cleanupDAO = new CleanupDAO();

    /** Deletes one bill completely. It disappears from the bill history and the reports. */
    public void deleteBill(Bill bill, User user, String reason) throws SQLException, ClubException {
        requireOwner(user, "delete a bill");
        String cleanReason = Validator.requireNotEmpty(reason, "Reason");
        if (cleanReason.length() > 200) throw new BusinessException("Please keep the reason under 200 letters.");
        if (!cleanupDAO.deleteBill(bill.getId(), user.getFullName(), cleanReason)) {
            throw new BusinessException("This bill was already deleted.");
        }
        AppLogger.info("Bill " + bill.getBillNumber() + " DELETED by " + user.getUsername() + ": " + cleanReason);
    }

    /**
     * Deletes all bills, games, payments, food orders, membership sales, bookings and expenses.
     * Returns the safety backup that was made first.
     */
    public File startFresh(User user, boolean alsoCustomers) throws SQLException, IOException, BusinessException {
        requireOwner(user, "delete the history");
        if (cleanupDAO.countRunningGames() > 0) {
            throw new BusinessException("A game is still running. End or cancel every game on the Tables screen first.");
        }
        File backup = new BackupService().backupNow("BEFORE_START_FRESH");   // throws if the backup fails: nothing is deleted
        cleanupDAO.startFresh(alsoCustomers);
        AppLogger.info("START FRESH by " + user.getUsername() + (alsoCustomers ? " (customers too)" : "") + "; backup " + backup.getName());
        return backup;
    }

    private void requireOwner(User user, String action) throws BusinessException {
        if (!user.canCorrectFinancialRecords()) throw new BusinessException("Only the owner can " + action + ".");
    }
}
