# IOU

Offline-first Android debt ledger for people who lend, borrow, or track shared expenses regularly — multi-currency, recurring-ready, and backed up to your own local storage or WebDAV instead of locking your records in someone else's cloud.

<p>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/sherifkhalifa/IOU">
    <img src="docs/badges/obtainium.svg" alt="Get it on Obtainium" height="72" />
  </a>
  &nbsp;&nbsp;
  <a href="https://github.com/sherifkhalifa/IOU/releases/latest">
    <img src="docs/badges/github.svg" alt="Get it on GitHub" height="72" />
  </a>
  &nbsp;&nbsp;
  <a href="https://github.com/sponsors/sherifkhalifa">
    <img src="docs/badges/sponsor.svg" alt="Sponsor on GitHub" height="72" />
  </a>
</p>

<p>
  <a href="https://github.com/sherifkhalifa/IOU#permissions--privacy">
    <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 7.0+ (API 24+)" />
  </a>
  <a href="https://github.com/sherifkhalifa/IOU">
    <img src="https://img.shields.io/badge/Package-com.ioudebt011-2055B8?style=flat-square" alt="Package com.ioudebt011" />
  </a>
  <a href="https://github.com/sherifkhalifa/IOU/releases/latest">
    <img src="https://img.shields.io/github/v/release/sherifkhalifa/IOU?style=flat-square&logo=github" alt="Latest Release" />
  </a>
  <a href="https://github.com/sponsors/sherifkhalifa">
    <img src="https://img.shields.io/badge/Sponsor-GitHub%20Sponsors-DB61A2?style=flat-square&logo=githubsponsors&logoColor=white" alt="Sponsor on GitHub" />
  </a>
</p>

**Install (1 line):** Download [**`IOU.apk`**](https://github.com/sherifkhalifa/IOU/releases/latest/download/IOU.apk) from the [latest GitHub Release](https://github.com/sherifkhalifa/IOU/releases/latest) (or tap **Add to Obtainium** above) and install it.

**First run (3 lines):**
1. Tap **+** to add a person (or pick from your contacts) and optionally put them in a folder.
2. Open a person and tap **+** to record **They Owe (+)** or **I Owe (-)** with currency, note, math expression, or recurrence.
3. Open **Settings → Backup & Restore** to turn on automatic local backups or connect your own **WebDAV** server.

---

## Index

1. [Why IOU?](#why-iou)
2. [Features Guide](#features-guide)
   - [Tabs & Folders](#tabs--folders)
   - [Auto-Delete Old Debts](#auto-delete-old-debts)
   - [Debts, Payments & Partial Pay](#debts-payments--partial-pay)
   - [Recurring Transactions](#recurring-transactions)
   - [Calculator, Currencies & Search](#calculator-currencies--search)
   - [PDF Export, Recycle Bin & Undo](#pdf-export-recycle-bin--undo)
   - [App Lock, Themes & Languages](#app-lock-themes--languages)
3. [Backups & Cloud Sync](#backups--cloud-sync)
4. [Automatic Updates with Obtainium](#automatic-updates-with-obtainium)
5. [Permissions & Privacy](#permissions--privacy)
6. [FAQ](#faq)
7. [Build from Source](#build-from-source)

---

## Why IOU?

- **You own your data:** Everything is stored locally on your phone with portable backups and optional **WebDAV** sync (Nextcloud, OwnCloud, Synology, or any WebDAV server).
- **Made for everyday tracking:** Multiple currencies, recurring entries, partial payments, settlements, and PDF statements.
- **Fast & private:** Smooth tab swiping, built-in calculator, Recycle Bin safety net, Undo/Redo, and optional PIN/fingerprint lock.

---

## Features Guide

### Tabs & Folders
- Swipe smoothly between **People**, **Favorites**, and **Debts**.
- Switch between grid, list, and dialer-style layouts.
- Create custom **Folders** (e.g., *Family*, *Work*, *Trips*) and multi-select contacts to **Move**, **Copy**, **Pin**, **Favorite**, **Archive**, or **Delete**.

### Auto-Delete Old Debts
- Open a contact → three-dot menu → **Auto-Delete**.
- Choose **Days**, **Months**, or **Years** and enter a number (default: **2 months / 60 days**), then confirm once.
- A small `Auto-del` badge appears next to that person.
- Old entries move to the Recycle Bin automatically, while active recurring debts keep their schedule alive so future repeats continue normally.

### Debts, Payments & Partial Pay
- **They Owe (+):** Money others owe you (green).
- **I Owe (-):** Money you owe others (red).
- Tap any transaction to open the full-screen **Transaction Details** view with **Edit** and **Delete** in the top bar, and large **Close** (left) and **Edit** (right) buttons at the bottom.
- **Partial Payment (`Record Payment`):** Select **exactly one debt** inside a contact's list to record a partial payment against it.

### Recurring Transactions
- Repeat entries daily, weekly, monthly, or yearly.
- Choose a stop condition: **Indefinitely**, **Until Date**, or **Number of Times**.
- Pause, resume, or batch-stop recurring series anytime.
- Separate recurring dates stay distinct so unrelated debts with the same amount are never merged.

### Calculator, Currencies & Search
- Type math directly in the amount box (e.g., `120+45.5*2`).
- Supports `EGP`, `USD`, `EUR`, `SAR`, `AED`, `GBP`, `KWD`, `QAR`, and custom currency codes.
- Use **Advanced Search** to filter by name, note, amount, date, direction, currency, or recurrence.

### PDF Export, Recycle Bin & Undo
- Export clean **PDF statements** per person or overall **PDF reports**.
- Deleted contacts and debts stay in the **Recycle Bin for 30 days** before permanent deletion.
- Deleted debts show the person's name underneath and open a read-only preview on tap.
- Use **Undo / Redo** to revert or replay recent changes.

### App Lock, Themes & Languages
- Protect the app with a **PIN** and optional **Biometric (Fingerprint/Face)** unlock.
- **7 color themes** (Classic Blue, Emerald Green, Deep Navy, Royal Purple, Charcoal Slate, Coral Red, Dark AMOLED) with Light, Dark, and System modes.
- **5 languages:** English, Arabic (Egyptian, full RTL), French, Spanish, German.

---

## Backups & Cloud Sync

- **Local Backups:** Saved automatically after changes and on schedule (portable SQLite/JSON format).
- **Backup Recycle Bin Limit:** Enabled by default in **Settings → Backup & Restore** to keep **2 recycled backups per day** (60 max over 30 days). Older extras are permanently deleted automatically.
- **WebDAV Cloud Sync:** Configure any WebDAV server in **Settings → WebDAV Cloud Sync**.
  - Default sync interval: every **24 hours** (changeable in the WebDAV Cloud Sync dialog).
  - The top-bar sync icon shows a **red `!`** whenever either your local backup or WebDAV cloud sync (when enabled) is older than **24 hours**.

---

## Automatic Updates with Obtainium

Tap [**Add to Obtainium**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/sherifkhalifa/IOU), or add it manually in [Obtainium](https://github.com/ImranR98/Obtainium):

| Field | Value |
| :--- | :--- |
| **App Source URL** | `https://github.com/sherifkhalifa/IOU` |
| **APK Filter RegEx** | `IOU\.apk$` |
| **Package ID** | `com.ioudebt011` |

Each [GitHub Release](https://github.com/sherifkhalifa/IOU/releases) includes `IOU.apk` (stable filename for automatic updates) signed with the same key so updates install cleanly over older versions.

---

## Permissions & Privacy

| Permission | Purpose |
| :--- | :--- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Optional WebDAV cloud sync |
| `USE_BIOMETRIC` | Optional fingerprint/face App Lock |
| `READ_CONTACTS` | Picking names when adding a contact |
| Storage access | Choosing custom local backup folders |

No ads, no tracking, and no required third-party account.

---

## FAQ

- **Why does Google Play Protect ask to scan the APK?** APKs installed directly from GitHub often trigger a scan prompt because they aren't downloaded from the Play Store. Always download `IOU.apk` only from the [official Releases page](https://github.com/sherifkhalifa/IOU/releases).
- **Why won't a new update install over my old version?** Both APKs must be signed with the same release key.
- **Why is there a red `!` on the sync icon?** Either your local backup or your WebDAV cloud sync (if turned on) hasn't completed in the last 24 hours. Tap the sync icon to sync now.

---

## Build from Source

Requires **JDK 21** and the **Android SDK (API 36)**.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

See [`CHANGELOG.md`](CHANGELOG.md) for version history.

---

## Support Development

If IOU helps you stay organized, you can support ongoing development on [GitHub Sponsors](https://github.com/sponsors/sherifkhalifa).
