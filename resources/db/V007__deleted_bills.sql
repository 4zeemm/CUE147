-- =====================================================================
--  CUE 147 database version 7: the owner can delete bills.
--  A deleted bill is gone from the bill history and the reports. This small list remembers
--  WHICH bill was deleted, by whom and why (so partners can see it). "Start fresh" clears it too.
-- =====================================================================

CREATE TABLE IF NOT EXISTS deleted_bills (
    deleted_id    INT AUTO_INCREMENT PRIMARY KEY,
    bill_number   VARCHAR(20) NOT NULL,
    bill_date     DATETIME NOT NULL,
    customer_name VARCHAR(100) NOT NULL,
    table_name    VARCHAR(50) NOT NULL,
    final_amount  DECIMAL(10,2) NOT NULL,
    payment       VARCHAR(20) NOT NULL,          -- PAID, UNPAID, CANCELLED ... at the moment it was deleted
    deleted_at    DATETIME NOT NULL,
    deleted_by    VARCHAR(100) NOT NULL,         -- name of the owner who deleted it
    reason        VARCHAR(200) NOT NULL
);

-- "Start fresh" makes a safety backup first; it appears in Settings > Backups with this kind
ALTER TABLE backup_log
    MODIFY kind ENUM('AUTOMATIC','MANUAL','BEFORE_RESTORE','RESTORED','BEFORE_START_FRESH') NOT NULL;
