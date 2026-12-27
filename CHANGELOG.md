# Changelog

All notable changes to **IOU** (`com.ioudebt011`) are documented in this file.
GitHub Releases use semantic versioning (`v3.0.0`, no run number appended).

## [3.0.0] — 2026-12-27

### Added
- **Auto-Merge Old Debts (replaces Auto-Delete):** Keeps existing per-contact intervals automatically without disabling them. Combines debts older than the limit into one `Old Debts` entry per currency, preserves the exact oldest merged timestamp, updates the note (`From dd/MM/yyyy to dd/MM/yyyy`) as newer debts age in, keeps active recurring schedules alive, and shows the `Auto-merge` badge.
- **Live Auto-Saved Single Database (`database/iou_database.db`):** Automatically mirrors all data and app settings on a debounced background thread into `<Backup Folder>/database/iou_database.db` (survives uninstall) with a **Restore DB** button right next to **Restore File** in **Settings → Backup & Restore**.
- **WebDAV Free Providers `?` Help Overlay:** Added a `?` button beside **WebDAV Credentials** listing Koofr, InfiniCLOUD, Disroot, adminForge, and Nextcloud with one-tap URL copy and App Password tips.
- **Repository App Icon:** Exported the IOU adaptive launcher icon to `docs/icon.svg` and added it to the top of `README.md`.
- **External Link Indicator on Support:** Added an external-link arrow next to **Sponsor on GitHub** in Settings and the About dialog.

### Improved
- **Immediate Cloud Sync Indicator on App Open:** Auto-sync now spins the top-bar sync icon immediately upon opening the app when overdue (no background sync added; 15-minute failure cooldown preserved).
- **Clean Release Versioning:** Removed the GitHub Actions run-number suffix from `VERSION_NAME`, APK filename, and release tags (`v3.0.0`).

## [2.0.0] — 2026-12-27

### Added
- **GitHub Sponsors Button:** Added a heart **Sponsor** button right next to the **Sync** button in the home top bar, a **Sponsor on GitHub** option in **Settings → Support Us**, a **Sponsor** action inside the About dialog, a large **Sponsor** badge in `README.md`, and `.github/FUNDING.yml` for the native GitHub repo Sponsor button.
- **Per-Person Auto-Delete:** Automatically move a contact's old debts to the Recycle Bin after a configurable duration (**Days**, **Months**, or **Years**; default 2 months / 60 days) with smooth expandable controls, single confirmation step, and an `Auto-del` badge on contact cards and profile headers. Preserves active recurring series so future repeats continue normally.
- **Backup Recycle Bin Daily Cap:** Checkbox in Settings to limit recycled backups per day (enabled by default: **2 per day**, up to 60 max across 30 days) with automatic pruning locally and on WebDAV.
- **WebDAV Auto Sync Frequency Selector:** Choose sync frequency directly inside the WebDAV Cloud Sync dialog (default: every **24 hours**).
- **24-Hour Stale Sync Alert:** Red `!` badge on the sync button when either the local backup or WebDAV cloud sync (if enabled) is older than 24 hours.
- **Recycle Bin Details & Contact Names:** Shows the person's name under each deleted debt and opens a read-only details dialog on tap.
- **Full-Screen Transaction Details:** Replaced the modal dialog with a dedicated full-screen view featuring **Close** (left) and **Edit** (right) pinned at the bottom, plus **Edit** and **Delete** icons in the top bar.
- **Documentation & Launch Kit:** Added `README.md` (manual, index, Obtainium & GitHub badges), `CHANGELOG.md`, and `LAUNCH_POSTS.md`.

### Changed
- **Record Payment Menu Placement:** Removed `Record Payment` from the default contact three-dot menu; it now appears only in selection mode when **exactly 1** debt is selected.
- **Faster Tab Swiping:** Smoother, lower-threshold swiping between **Favorites**, **People**, and **Debts** tabs.
- **Recycle Bin Selection Styling:** Softened selection highlight to match other screens.
- **Sync Time Display:** Shortened Cloud wording and allowed wrapping so timestamps are no longer cut off with `...`.

### Security & Privacy
- Removed uploaded chat screenshots and backup attachments from workspace assets and added strict `.gitignore` rules to prevent accidentally committing them.

## [1.0.x] — Initial Public Builds
- Offline-first Android debt ledger built with Kotlin, Jetpack Compose, and Room (SQLite).
- People, Favorites, and Debts tabs with custom folders, pinning, archiving, and batch multi-select.
- Multi-currency ledger (`EGP`, `USD`, `EUR`, `SAR`, `AED`, `GBP`, `KWD`, `QAR` + custom codes).
- Recurring debts/payments with stop conditions (indefinite, until date, occurrences).
- Built-in calculator input, advanced search/filter/sort, and PDF statements/reports.
- Local SQLite/JSON backup & restore, optional WebDAV sync, Recycle Bin (30-day retention), and Undo/Redo.
- App Lock with PIN and biometric unlock, 7 color themes (incl. AMOLED), and 5 languages (English, Arabic RTL, French, Spanish, German).
- Automated GitHub Actions release builds (`IOU.apk` + `IOU-v1.0.<run>.apk`) compatible with Obtainium.

---

### Release Notes Template (Copy for tagged releases)

```markdown
### IOU vX.Y.Z

**Highlights**
- Added: ...
- Improved: ...
- Fixed: ...

**Install / Update**
- Download `IOU.apk` below or update automatically via **Obtainium**.
- Package: `com.ioudebt011` | Min Android: 7.0 (API 24+)
```
