-- =====================================================================
--  CUE 147 database version 6: a timer for each game, set by the staff.
--  timer_ends_at = the moment the alarm rings; NULL = no timer for this game.
--  Stored in the database, so every counter computer rings for the same game.
-- =====================================================================

ALTER TABLE sessions ADD COLUMN timer_ends_at DATETIME NULL;
