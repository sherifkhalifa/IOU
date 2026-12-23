# GitHub Metadata & Launch Post Templates

Copy-paste templates to publish **IOU** cleanly across GitHub and Android communities.
Replace `YOUR_USERNAME/YOUR_REPO` with your real repository path before posting.

> **Privacy Reminder:** Only attach **new, anonymized screenshots or a short GIF** created with dummy names and sample amounts. Never post personal data or chat screenshots.

---

## 1. GitHub Repository Setup (For Search Discovery)

**About → Description (1 line):**
> Offline-first Android debt ledger with multi-currency entries, recurring dues, PDF statements, and local/WebDAV backups.

**About → Topics (add these tags):**
```text
android
kotlin
jetpack-compose
material3
debt-tracker
iou
expense-tracker
personal-finance
offline-first
webdav
sqlite
room-database
pdf-export
obtainium
privacy
multi-currency
```

**Before sharing your repo publicly:**
- [ ] Push a tagged release (`v1.0.x`) with `IOU.apk` attached and concise release notes.
- [ ] Confirm the **Obtainium** button in `README.md` points to your real repo URL.
- [ ] Add **one clean hero screenshot or GIF** (`docs/preview.png`) using sample data only.
- [ ] Choose and add an open-source `LICENSE` file (e.g., MIT or GPL-3.0) if you want open-source distribution or F-Droid review.

---

## 2. Reddit — `r/androidapps`

**Title:**
`[DEV] IOU — Offline-first debt ledger with multi-currency, recurring dues, PDF export & WebDAV backup`

**Body:**
```markdown
Hi everyone,

I built **IOU**, a lightweight offline-first Android app to track who owes whom without forcing an account or locking your records inside a vendor cloud.

**What it does / why I built it:**
Most IOU apps either lock multi-currency/recurring entries behind subscriptions or keep everything in their own cloud. I wanted something fast and local-first where I still control my own backups.

**Key features:**
- People, Favorites, and Debts tabs with smooth swiping + custom folders
- Multi-currency per entry (`EGP`, `USD`, `EUR`, `SAR`, `AED`, `GBP`, `KWD`, `QAR` + custom codes)
- Recurring debts/payments (daily/weekly/monthly/yearly, stop conditions, pause/resume)
- Partial payments tied directly to a selected debt + built-in calculator input
- Export PDF statements per person or summary reports
- Recycle Bin (30-day safety net), Undo/Redo, and optional per-person Auto-Delete for old debts (keeps recurring series active)
- Automatic local SQLite/JSON backups (with daily recycle cap) + optional **WebDAV** cloud sync (default every 24h with a stale-sync warning badge)
- App Lock (PIN + Biometrics), 7 color themes (incl. AMOLED), and 5 languages (English, Arabic RTL, French, Spanish, German)

**Permissions (transparency):**
- `INTERNET` / `ACCESS_NETWORK_STATE` — optional WebDAV sync
- `USE_BIOMETRIC` — optional biometric App Lock
- `READ_CONTACTS` — picking contact names when adding a person
- Storage access — choosing custom local backup folders on device

**Download & Updates:**
- GitHub Releases: https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest
- Obtainium (auto-updates via `IOU.apk`): https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/YOUR_USERNAME/YOUR_REPO

I'd appreciate honest feedback — especially on the workflow, backup UX, and permissions!
```

---

## 3. XDA Forums (Android Apps & Games)

**Thread Title:**
`[APP][7.0+] IOU — Offline-First Debt & Expense Ledger (Multi-Currency | Recurring | PDF | WebDAV | Obtainium)`

**Thread Body:**
```markdown
### Overview
**IOU** is an offline-first Android debt ledger for people who lend, borrow, or track shared expenses regularly — multi-currency, recurring-ready, and backed up to your own local storage or WebDAV server.

**Screenshot / Preview:**
[Attach 1–3 clean demo screenshots using sample data only]

### Features
- **Fast Organization:** Swipeable People, Favorites, and Debts tabs, custom folders, pinning, archiving, and multi-select actions.
- **Accurate Bookkeeping:** They Owe (+) / I Owe (-), partial payments on selected debts, settlements, built-in calculator input, and multi-currency per entry.
- **Automation:** Recurring transactions with stop conditions + optional per-person Auto-Delete (keeps recurring schedules alive).
- **Reporting & Search:** Advanced search/filter/sort and PDF statement/report export.
- **Safety & Ownership:** 30-day Recycle Bin (with person name & read-only preview), Undo/Redo, local SQLite/JSON backup with daily retention cap, and optional WebDAV sync (default 24h with stale-sync `!` badge).
- **Security & Customization:** PIN/Biometric App Lock, 7 themes (including AMOLED), 5 languages (English, Arabic RTL, French, Spanish, German).

### Install & Auto-Update
- **Latest APK (`IOU.apk`):** https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest
- **Add to Obtainium:** https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/YOUR_USERNAME/YOUR_REPO
  - *Obtainium APK filter regex:* `IOU\.apk$`
- **Package ID:** `com.ioudebt011` | **Min Android:** 7.0 (API 24+)

### Permissions
- `INTERNET` / `ACCESS_NETWORK_STATE` (optional WebDAV sync)
- `USE_BIOMETRIC` (optional App Lock)
- `READ_CONTACTS` (optional contact picker)
- `MANAGE_EXTERNAL_STORAGE` (custom backup folder access on Android 11+)

### Changelog & Support
See `CHANGELOG.md` and GitHub Releases for version history. Report bugs or feature requests on GitHub Issues.
```

---

## 4. F-Droid Submission (Open Source Only)

> **Important Pre-Check Before Submitting to F-Droid:**
> F-Droid only accepts apps built **100% from open-source dependencies** with reproducible builds. Before filing an RFP/MR, resolve these items in the repo:
> 1. Add a recognized OSI-approved `LICENSE` file (e.g., GPL-3.0 or MIT).
> 2. Remove unused proprietary/Google Play libraries from `app/build.gradle.kts` (currently `firebase-ai`, `firebase-appcheck-recaptcha`, `firebase-appcheck-debug`, and `google-services` plugin).
> 3. Replace `MANAGE_EXTERNAL_STORAGE` with Storage Access Framework (`OpenDocumentTree`) if possible (also improves Play Protect/trust).
> 4. Add Fastlane metadata under `fastlane/metadata/android/en-US/` (`title.txt`, `short_description.txt`, `full_description.txt`, screenshots).

**F-Droid Short Description (≤ 80 chars):**
`Offline-first debt ledger with multi-currency, recurring dues, PDF & WebDAV`

**F-Droid Full Description:**
```text
IOU is an offline-first debt ledger for tracking who owes whom, partial payments, and recurring dues without requiring an account.

Features:
* People, Favorites, and Debts tabs with custom folders and batch actions
* Multi-currency support per transaction (EGP, USD, EUR, SAR, AED, GBP, KWD, QAR, and custom codes)
* Recurring transactions with stop conditions and pause/resume controls
* Per-person Auto-Delete for old entries (preserves active recurring series)
* Built-in calculator input and advanced search/filter/sort
* PDF statement and report export
* 30-day Recycle Bin with Undo/Redo
* Local SQLite/JSON backups with daily retention cap and optional WebDAV sync
* PIN and biometric App Lock, 7 themes (including AMOLED), and 5 languages (EN, AR RTL, FR, ES, DE)
```

---

## 5. Product Hunt (One-Shot Launch — Prepare Everything First!)

> **Rule:** Product Hunt is a **one-time launch** per major release — don't submit until your README, demo GIF/screenshots, GitHub Release APK, and Obtainium link are all live and tested.

**Tagline (≤ 60 chars):**
`Offline debt ledger with WebDAV backup & multi-currency`

**Short Description (≤ 260 chars):**
`Track who owes whom without handing your financial notes to a third-party cloud. Multi-currency, recurring dues, PDF statements, partial payments, biometric lock, and automated local or WebDAV backups — free on Android via GitHub & Obtainium.`

**Topics:** `Android`, `Personal Finance`, `Productivity`, `Open Source`, `Privacy`

**Maker First Comment:**
```text
Hey Product Hunt!

I built **IOU** because keeping track of shared expenses, loans, and recurring splits shouldn't require creating another account or trusting a random cloud service with your records.

What makes IOU different:
• **Offline-first & yours:** Local SQLite storage + portable SQLite/JSON backups + optional WebDAV sync every 24h (with a clear alert if local or cloud backup falls behind).
• **Real-world bookkeeping:** Multi-currency per entry, recurring transactions, partial payments linked to a specific debt, built-in calculator, and instant PDF statements.
• **Safety nets built in:** Undo/Redo, 30-day Recycle Bin, backup daily retention caps, and per-person auto-delete that keeps active recurring series running smoothly.

It's available as a signed APK on GitHub Releases and supports automatic updates via Obtainium. Would love to hear what features or workflows you'd want next!
```

**Launch-Day Checklist:**
- [ ] Demo GIF or 3–5 clean screenshots (light + dark/AMOLED, dummy data only)
- [ ] App icon (512×512 PNG exported cleanly)
- [ ] Live GitHub Release with `IOU.apk` + verified Obtainium link
- [ ] Clear one-line tagline, maker comment ready, and time set to reply to comments promptly
