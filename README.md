# CUE 147 - Snooker & Pool Club Management System
Java Swing + MySQL desktop app for the club counter. Runs on Windows and macOS (Java 17 or newer).

All computers at the club use **one shared MySQL database** on the club server, so everyone sees the same live data.

## Installing on a club computer
Download the installer for that computer (GitHub > Actions > Build installers, or the release page):
- **Windows:** `CUE 147-<version>.msi` - double-click, then start CUE 147 from the Start menu or the desktop shortcut.
- **Mac:** `CUE 147-<version>.dmg` - open it and drag CUE 147 to Applications.

The installers include their own Java, so nothing else needs to be installed. Only the club **server** needs MySQL
(see "Setting up the club server"). On first start, open **Database settings** on the login screen and point the
computer at the server.

## Build (developers)
The project uses Maven through the Maven Wrapper, so Maven does not need to be installed.

```
./mvnw package          # Mac/Linux: compiles, runs the JUnit tests, makes target/cue147-<version>.jar
mvnw.cmd package        # Windows
java -jar target/cue147-2.0.0-SNAPSHOT.jar
```
The MySQL driver is copied to `target/lib/` next to the jar. Windows and Mac installers come in Phase 5.

Installers (jpackage, bundles a Java runtime):
```
./build-installer.sh      # Mac .dmg  -> target/installer/
build-installer.bat       # Windows .msi (needs WiX v3 from wixtoolset.org)
```
GitHub Actions builds both: push a tag like `v2.0.0`, or run "Build installers" by hand; the files appear under
the workflow run (and on the release page for a tag).

Developer scripts (macOS, local MySQL in `~/cue147-mysql`): `./setup-db.sh` (once), `./run.sh`, `./test.sh`
(all automatic tests), `./upgrade-db.sh`, `./backup-db.sh`, `./start-mysql.sh`, `./stop-mysql.sh`.

## Daily use (counter staff)
- **Start a game:** Tables > Start Game > type the customer's name or phone. If they are new, press **Add new customer**
  (name and phone only). The customer's membership is shown at once.
- **End a game:** the checkout opens. Choose **Billed by**, add a discount if needed (Rs. or %, optional occasion),
  then press **Pay Cash** or **Pay UPI**. For a split bill, type the first amount, **Add Payment**, then pay the rest.
  The remaining amount is always shown; the bill closes only when it is fully paid. **Pay Later** keeps it unpaid
  (Billing > Checkout / Pay finishes it later).
- **Food & drinks:** while a game runs, press **Food & Drinks** on the table card and add items. They appear on the same
  bill. More items can also be added (or removed) at the checkout.
- **Memberships:** Membership > **Sell Membership** > search the customer > choose the plan > take the payment (split allowed).
  The dates are set automatically; buying again before the end extends the membership.
- The owner manages the **Billed by** names (Settings > Staff List), the **membership plan prices** (Settings > Membership Plans;
  a plan cannot be sold until its price is set) and the **menu** (Settings > Food & Drinks Menu).

## Owner: reports, expenses and backups
- **Reports:** choose a month and year. Revenue (table time, food & drinks, membership sales, minus discounts), expenses,
  profit, Cash vs UPI, totals per Billed-by person and per discount occasion, compared with the month before.
  Charts: the last 6 months and every day of the month. **Export CSV** (Excel) and **Export PDF**.
- **Expenses** are never overwritten: an edit keeps the old values (**Change History**); **Delete** only hides an expense
  (**Show deleted**) and it no longer counts in any total.
- **Backups (Settings > Backups):** a backup of the whole database is made automatically once a day while CUE 147 is open
  (folder and number of backups to keep are set per computer; default folder `CUE147 Backups` in the user's home).
  **Backup Now** and **Restore from Backup...** (asks twice, and makes a safety backup first). A backup made on one computer
  can be restored on another, e.g. to move the data to the club server.

## Database
- **Settings** are not in the code. Each computer saves them in `.cue147/database.properties` in the user's home folder
  (Windows: `C:\Users\NAME\.cue147\`). Change them with **Database settings** on the login screen
  (server address, port, database, user, password; **Test Connection** checks them).
- **Tables are created and updated by the app itself.** Every table change is a numbered file in `resources/db`
  (`V001__base_schema.sql`, ...). When a newer CUE 147 starts, it applies the missing files and keeps all data.
  Never edit an old file; add a new one and list it in `database/SchemaMigrator.java`.

## Setting up the club server (once)
The server is the computer that stays on during opening hours (for example the counter PC). On it:
1. Install **MySQL Server 8.4** (Windows: MySQL Installer from dev.mysql.com, "Server only"; choose *Run as Windows Service*
   and *Start at system startup*). Give the root user a strong password.
2. Open `sql/server-setup.sql`, change `CHANGE_THIS_PASSWORD` to a new strong password, and run it as root
   (MySQL Workbench: File > Open SQL Script, then Execute).
3. Allow other club computers to reach MySQL, **on the private club network only**. Windows PowerShell as administrator:
   `New-NetFirewallRule -DisplayName "MySQL for CUE 147" -Direction Inbound -Protocol TCP -LocalPort 3306 -Profile Private -Action Allow`
4. Give the server a fixed address in the Wi-Fi router (DHCP reservation). `ipconfig` shows the current address.
5. Turn off sleep while the club is open.
6. Start CUE 147 on the server. In **Database settings** enter `127.0.0.1`, user `cue147_app` and the password from step 2.
   The app creates all tables, the starting prices and tables, and the first logins (owner / owner123, staff / staff123
   - change these at once on the Staff screen).

Every other computer (staff PCs, the owner's Mac): start CUE 147, open **Database settings**, enter the server's address
(for example `192.168.1.20`), user `cue147_app` and the password, press **Test Connection**, then **Save**.

Never open port 3306 to the internet. Access from home goes through Tailscale (next section).

## Using CUE 147 from home (owner and partners)
The data stays on the club server. The owner and partners reach it from home through **Tailscale**, a free private
network app: only devices you approve can connect, and nothing is opened to the internet.
**Staff can only use CUE 147 at the club** (see "What keeps staff at the club" below).

**A. On the club server (once)**
1. Install Tailscale from tailscale.com/download and sign in with the owner's account (Google, Microsoft or Apple login).
2. Tailscale icon (near the clock) > **Settings** > turn on **Run unattended**, so it keeps working when nobody is logged in.
3. In the Tailscale admin page (login.tailscale.com > Machines) open the server > **Disable key expiry**,
   otherwise you would have to sign in on the server again every few months.
4. Note the server's Tailscale name (for example `club-server`) or its Tailscale address (`100.x.y.z`).
5. Let Tailscale devices reach MySQL. Windows PowerShell as administrator:
   `New-NetFirewallRule -DisplayName "MySQL for CUE 147 (Tailscale)" -Direction Inbound -Protocol TCP -LocalPort 3306 -RemoteAddress 100.64.0.0/10 -Action Allow`
6. In MySQL's settings file `my.ini` (Windows: `C:\ProgramData\MySQL\MySQL Server 8.4\my.ini`), under `[mysqld]` add
   the line `skip_name_resolve=ON`, then restart the MySQL service. MySQL then sees each computer's address,
   which CUE 147 uses to tell the club network apart from home.

**B. On your laptop and each partner's laptop**
1. Install Tailscale and sign in. Partners: the owner shares the club server with them
   (admin page > Machines > the server > **Share...**), so they can reach only that one computer.
2. Install CUE 147 (Windows .msi or Mac .dmg).
3. Login screen > **Database settings**: server = the Tailscale name or `100.x.y.z` address from A4, user `cue147_app`,
   the password, **Test Connection**, **Save**. This works at home and at the club.

**C. Partner logins**
The owner adds each partner on the **Staff** screen with role **Owner** (their own username and password).
Partners then see everything the owner sees: dashboard, reports, expenses and settings.
Switch a login off on the same screen when someone leaves.

**What keeps staff at the club**
- Staff computers never get Tailscale, so from home they cannot reach the server at all.
- On top of that, CUE 147 refuses a **staff** login unless the computer is on the club network
  (MySQL sees a club address such as `192.168.1.25`). From home a staff member sees
  "Staff accounts can only be used at the club." Owner logins work from everywhere.
- Club PCs use the server's normal club address (for example `192.168.1.20`), **not** the Tailscale address.

If the club internet or the server is off, home access stops until it is back; the club computers keep working
on the club network.

## Moving existing data to the club server
1. On the old computer: `./backup-db.sh` (makes `backups/cue147-DATE.sql`). Copy that file to the server.
2. On the server, after steps 1-2 above and **before** step 6: import the file into the `cue147` database
   (MySQL Workbench: Server > Data Import > Import from Self-Contained File, target schema `cue147`;
   or `mysql -u root -p cue147 < cue147-DATE.sql`).
3. Start CUE 147 on the server: it recognises the existing data and only adds what is missing.

## Screens
The sidebar shows the screens used every day first - Dashboard, Tables, Customers, Bookings, Billing, Membership -
and then, for the owner only, an **ADMIN** group: Expenses, Reports, Staff and Settings (prices, billing rules,
appearance, club details, staff list, membership plans, food & drinks menu, backups).

The **dashboard** shows today's and this month's money, unpaid bills, how many tables are free, busy or under
maintenance, the live games, the next bookings and the memberships ending within 14 days.

## Project layout
- `src/` packages: `app` `model` `dao` (all SQL) `service` (business rules) `database` (connection, settings, migrations) `exception` `util` `ui`
- `resources/db` database migrations, `sql/` one-time database/user scripts, `test/` JUnit tests (Maven) and the test programs run by `./test.sh`
- `CLAUDE.md` the full requirements and the phase plan. `docs/` report, presentations, screenshots, `test-results/`
