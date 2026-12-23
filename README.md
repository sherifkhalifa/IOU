# IOU

Offline-first Android debt ledger for people who lend, borrow, or track shared expenses regularly — multi-currency, recurring-ready, and backed up to your own local storage or WebDAV instead of locking your records in someone else's cloud.

[![Add to Obtainium](https://img.shields.io/badge/Obtainium-Add%20App-6C47FF?style=for-the-badge&logo=android&logoColor=white)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/YOUR_USERNAME/YOUR_REPO)
[![Latest GitHub Release](https://img.shields.io/github/v/release/YOUR_USERNAME/YOUR_REPO?label=GitHub%20Release&style=for-the-badge&logo=github)](https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#requirements)
[![Package](https://img.shields.io/badge/Package-com.ioudebt011-2055B8?style=for-the-badge)](#obtainium-setup)

> **Setup Note:** Replace `YOUR_USERNAME/YOUR_REPO` in the badges and links above with your GitHub repository path. Add a single clean demo screenshot or GIF (with dummy data only — never personal data) at `docs/preview.png` and uncomment the preview image line below.

<!-- ![IOU App Preview](docs/preview.png) -->

**Install (1 line):** Download **`IOU.apk`** from the [latest GitHub Release](https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest) (or tap **Add to Obtainium** above) and install it.

**First run (3 lines):**
1. Tap **+** to add a person (or pick from your contacts) and optionally group them in a folder.
2. Open a person and tap **+** to record **They Owe (+)** or **I Owe (-)** with currency, note, math expression, or recurrence.
3. Open **Settings → Backup & Restore** to enable automatic local backups or connect your own **WebDAV** server.

---

## Index

1. [Why IOU?](#why-iou)
2. [Requirements](#requirements)
3. [User Manual](#user-manual)
   - [Navigation: People, Favorites & Debts](#navigation-people-favorites--debts)
   - [Folders & Organization](#folders--organization)
   - [Contacts & Per-Person Auto-Delete](#contacts--per-person-auto-delete)
   - [Recording Debts, Payments & Settlements](#recording-debts-payments--settlements)
   - [Viewing, Editing & Partial Payments](#viewing-editing--partial-payments)
   - [Recurring Transactions](#recurring-transactions)
   - [Built-in Calculator](#built-in-calculator)
   - [Multi-Currency Support](#multi-currency-support)
   - [Search, Filters & Sorting](#search-filters--sorting)
   - [PDF Statements & Reports](#pdf-statements--reports)
   - [Recycle Bin & Undo/Redo](#recycle-bin--undoredo)
   - [App Lock & Biometrics](#app-lock--biometrics)
   - [Themes & Languages](#themes--languages)
4. [Backups & Cloud Sync Manual](#backups--cloud-sync-manual)
5. [Obtainium Setup](#obtainium-setup)
6. [Building from Source & Releases](#building-from-source--releases)
7. [Privacy, Permissions & Play Protect Notes](#privacy-permissions--play-protect-notes)
8. [Troubleshooting & FAQ](#troubleshooting--faq)
9. [Changelog & Promotion Kit](#changelog--promotion-kit)

---

## Why IOU?

- **You own your data:** Stored locally in SQLite (Room) with portable SQLite/JSON backups and optional **WebDAV** sync (Nextcloud, OwnCloud, Synology, or any WebDAV host).
- **Built for real-life bookkeeping:** Multi-currency per entry, recurring debts (with safe auto-cleanup that keeps recurring series alive), partial payments, settlements, and PDF statements.
- **Fast daily workflow:** Smooth swipeable tabs, built-in calculator input, multi-select batch actions, Undo/Redo, Recycle Bin safety net, and optional PIN/biometric lock.

---

## Requirements

- Android **7.0 (API 24)** or newer (compiled/targeted for Android API 36).
- Optional: A WebDAV server if you want automated off-device cloud backups.

---

## User Manual

### Navigation: People, Favorites & Debts
The home screen uses three fast-swiping tabs:
- **People:** All active contacts (or filtered by selected folder). Supports grid, list, and dialer-style layouts.
- **Favorites:** Starred/pinned contacts for quick one-tap access.
- **Debts:** Cross-contact ledger of transactions with sub-filters and an optional balance summary card.

### Folders & Organization
- Create custom folders with icons to separate contexts (e.g., *Family*, *Work*, *Trips*, *Rent*).
- Multi-select contacts to **Move (Cut)** or **Copy** to folders, **Pin to Top**, **Add/Remove Favorites**, **Archive**, or **Delete**.

### Contacts & Per-Person Auto-Delete
- Add contacts manually or pick them from your phone address book.
- **Auto-Delete old debts (per person):**
  1. Open a contact → three-dot menu → **Auto-Delete**.
  2. Toggle it on, pick a unit (**Days**, **Months**, or **Years**), and enter a number (default: `2 months` / `60 days`).
  3. Confirm once in the confirmation dialog.
  - A compact badge (`Auto-del 60d`) appears next to the contact on both the home card and profile header.
  - Entries older than the threshold are moved to the Recycle Bin automatically.
  - **Recurring safety:** If an active recurring series head is older than the cutoff, its recurrence series metadata is preserved and shielded from the 30-day Recycle Bin purge so future repeats continue on schedule.

### Recording Debts, Payments & Settlements
- **They Owe (+):** Money others owe you (shown in green).
- **I Owe (-):** Money you owe others (shown in red).
- **Payments & Settlements:** Record repayments directly or settle a contact's running balance cleanly.
- Each entry supports amount, date & time, currency, optional description/note, and optional recurrence.

### Viewing, Editing & Partial Payments
- Tap any entry to open the full-screen **Transaction Details** view showing type badge, amount, contact name, date/time, currency, recurrence status, and note.
- Actions available on **Transaction Details**:
  - **Top bar:** Back, **Edit** icon, and **Delete** icon.
  - **Bottom bar:** Large **Close** button (left) and **Edit** button (right), fixed in place for easy one-hand reach.
- **Partial Payment (`Record Payment`):**
  - Available in selection mode inside a contact's screen **only when exactly 1 debt is selected**, ensuring partial payments are always tied to a specific transaction rather than applied ambiguously.

### Recurring Transactions
- Schedule repeating entries (Daily, Weekly, Monthly, Yearly, etc.).
- Stop conditions: **Indefinitely**, **Until Date**, or **Number of Times**.
- Pause, resume, or batch-stop/resume recurring payments from the multi-select menu.
- Repeat entries keep distinct records for each due date so unrelated debts of the same amount are never accidentally merged.

### Built-in Calculator
- Enter arithmetic expressions directly in the amount field (e.g., `120+45.5*2`) without switching to a separate calculator app.

### Multi-Currency Support
Built-in currencies (plus custom currency codes):
- `EGP` (Egyptian Pound — default)
- `USD` (US Dollar)
- `EUR` (Euro)
- `SAR` (Saudi Riyal)
- `AED` (UAE Dirham)
- `GBP` (British Pound)
- `KWD` (Kuwaiti Dinar)
- `QAR` (Qatari Riyal)

### Search, Filters & Sorting
- Global and per-contact **Advanced Search** by name, note, amount, date range, direction, currency, or recurrence status.
- Flexible sorting and filter chips across tabs.

### PDF Statements & Reports
- Export clean **PDF statements** per person or overall summary **PDF reports** to share via email, messaging, or printing.

### Recycle Bin & Undo/Redo
- Deleted contacts and debts stay in the **Recycle Bin for 30 days** before permanent deletion.
- Every deleted debt displays the **person's name** underneath and opens a **read-only details dialog** on tap.
- Supports batch **Restore** and **Delete Forever** with soft highlight selection styling.
- **Undo / Redo** toolbar buttons let you revert or replay recent changes immediately.

### App Lock & Biometrics
- Enable **App Lock** in Settings with a custom **PIN** and optional **Biometric (Fingerprint/Face)** unlock.

### Themes & Languages
- **7 Color Themes:** Classic Blue, Emerald Green, Deep Navy, Royal Purple, Charcoal Slate, Coral Red, Dark AMOLED (with Light, Dark, and System modes).
- **5 Languages:** English, Arabic (Egyptian, full RTL), French, Spanish, German.

---

## Backups & Cloud Sync Manual

### Local Backups
- Saved automatically after user changes and on the configured schedule.
- Portable **SQLite** and **JSON** export/restore including contacts, debts, folders, recurrence state, `auto_delete_days`, and preferences.
- **Backup Recycle Bin Daily Cap:**
  - Enabled by default in **Settings → Backup & Restore**.
  - Default limit: **2 recycled backups per day** (up to **60 backups max** over 30 days).
  - Older extras exceeding the daily cap are permanently removed locally (and on WebDAV if enabled).

### WebDAV Cloud Sync
- Connect any WebDAV-compatible server (Nextcloud, OwnCloud, Synology, etc.) in **Settings → WebDAV Cloud Sync**.
- **Default frequency:** Every **24 hours** (`EVERYDAY`), changeable via the **Auto Sync Frequency** selector inside the WebDAV Cloud Sync dialog (kept in sync with Backup & Restore).
- **Stale Sync Warning Badge:**
  - The top-bar sync icon shows a **red `!` badge** whenever **either** your local backup **or** your WebDAV cloud sync (when enabled) is older than **24 hours** (or has never run).
  - The subtitle displays both timestamps clearly (e.g., `Backup: Just now • Cloud: 13h ago`).

---

## Obtainium Setup

Tap the **Add to Obtainium** badge at the top of this README, or add manually in [Obtainium](https://github.com/ImranR98/Obtainium):

| Field | Value |
| :--- | :--- |
| **App Source URL** | `https://github.com/YOUR_USERNAME/YOUR_REPO` |
| **APK Filter RegEx** | `IOU\.apk$` |
| **Package ID** | `com.ioudebt011` |

Every GitHub Release created by `.github/workflows/release.yml` attaches both `IOU.apk` (fixed name for Obtainium updates) and `IOU-v1.0.<run>.apk`, signed with the same persistent release keystore so updates install cleanly over older versions.

---

## Building from Source & Releases

### Local Build
```bash
# Requires JDK 21 and Android SDK (API 36)
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

### Automated GitHub Actions Releases
The repository includes two workflows under `.github/workflows/`:
- `release.yml`: Builds a minified, signed release APK on push to `main`/`master`, tags matching `v*`, or manual dispatch, then publishes `IOU.apk` + `IOU-v1.0.<run>.apk`.
  - Required GitHub Secrets: `KEYSTORE_BASE64`, `SIGNING_PASSWORD`.
- `delete-old-releases.yml`: Manual cleanup workflow (`keep_latest` or `delete_all`, with `dry_run` preview enabled by default).

---

## Privacy, Permissions & Play Protect Notes

| Permission | Purpose |
| :--- | :--- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Optional WebDAV cloud sync |
| `USE_BIOMETRIC` | Optional fingerprint/face App Lock |
| `READ_CONTACTS` | Importing names/numbers when adding a person |
| `MANAGE_EXTERNAL_STORAGE` *(+ legacy storage ≤ API 32)* | Choosing custom local backup folders on disk |

- No ads, no user tracking, and no forced third-party cloud account.
- **Note on Google Play Protect prompts:** APKs sideloaded directly from GitHub with a personal signing key commonly trigger Google's *"Scan app?"* prompt until the package and signing certificate gain reputation (or are distributed through Google Play). Always verify you downloaded `IOU.apk` directly from the official GitHub Releases page.

---

## Troubleshooting & FAQ

- **App won't update over an older version:** Make sure both APKs were signed with the exact same release keystore (`KEYSTORE_BASE64`). Debug and release signatures cannot install over each other.
- **Red `!` on the sync icon:** Either your local backup or your WebDAV cloud sync (if enabled) hasn't succeeded in the last 24 hours. Tap the sync icon to run a manual sync or check your WebDAV credentials/network.
- **Deleted recurring debt still repeats:** By design, when per-person Auto-Delete removes an old recurring head, its series schedule stays active so future entries generate normally. Pause/stop the recurrence manually if you want it to stop completely.
- **Never commit personal screenshots or backups:** `.gitignore` ignores `/public/assets/aistudio/`, `Screenshot_*.jpg`, `Screenshot_*.png`, `backup_*.txt`, `*.iou`, `*.sqlite`, and `*.db`.

---

## Changelog & Promotion Kit

- Version history: [`CHANGELOG.md`](CHANGELOG.md)
- GitHub Topics, Release Notes format & community post templates (Reddit `r/androidapps`, XDA, F-Droid, Product Hunt): [`LAUNCH_POSTS.md`](LAUNCH_POSTS.md)

## Contributing

Issues and pull requests are welcome. Please use anonymized/dummy data in any screenshots, bug reports, or test cases.
