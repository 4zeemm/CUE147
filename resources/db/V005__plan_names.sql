-- =====================================================================
--  CUE 147 database version 5: new membership plan names.
--  Monthly -> Silver, Quarterly -> Gold, Yearly -> Platinum.
--  Only the names change: months, prices, discounts and every membership already sold stay the same
--  (a sold membership points to its plan by plan_id, so old sales show the new name).
--  From now on the owner can rename plans in Settings > Membership Plans.
-- =====================================================================

UPDATE membership_plans SET name = 'Silver'   WHERE name = 'Monthly';
UPDATE membership_plans SET name = 'Gold'     WHERE name = 'Quarterly';
UPDATE membership_plans SET name = 'Platinum' WHERE name = 'Yearly';
