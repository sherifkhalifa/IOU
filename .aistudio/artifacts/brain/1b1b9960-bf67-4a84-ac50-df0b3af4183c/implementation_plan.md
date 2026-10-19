# Debt Manager - Implementation Plan (Simple & Clean)

A minimal, fast, native Android debt ledger focused on simplicity: no charts, no complicated graphs, just clean numbers, simple lists, and straightforward debt and sub-payment management.

---

### User Review & Critical Decisions

> [!IMPORTANT]
> The plan has been simplified based on your feedback:
> - **No Charts or Complications**: All charts, graphs, and complex visual widgets are completely omitted. The interface relies solely on clean numbers, clear badges, and straightforward lists.
> - **Lightweight & Fast**: Pure native Android (Jetpack Compose, Room SQLite, native PDF Canvas, zero heavy libraries). Small APK size and instant responsiveness.
> - **Clear Sub-Payments / Installments**: Record partial repayments directly under any specific debt (e.g. 100 EGP paid towards a 1,000 EGP debt, showing 900 EGP left).
> - **Favorites & Simple Tabs**: Quick tabs: All, Favorites ⭐, They Owe, I Owe, Settled.
> - **Initials Avatar with Color**: Clean circular badge with contact initials and deterministic vibrant background color.
> - **Multi-Select & Batch Deletion**: Select individual items, or use one-tap "Select All", "First 5/10", "Last 5/10" shortcuts, then batch delete.
> - **Built-in Calculator Icon**: Quick pop-up arithmetic keypad to compute sums directly into the amount field.
> - **Global & In-Contact Search**: Fast text filtering across contacts, descriptions, amounts, and payment notes.
> - **Backup & Restore**: Daily local backup keeping the 3 latest snapshots (auto-cleanup of older ones) plus Google Drive backup/restore.

---

### 1. Overview & Core Concept

**Debt Manager** keeps personal finances simple and transparent without unnecessary clutter:
- **Direct Numbers**: Clean hero summary of Total I Owe, Total They Owe, and Net Balance in plain, legible typography.
- **Hierarchical Records**: Tap any debt to expand its list of partial payments and log a new payment in two taps.
- **Instant Search**: Search bar right at the top to filter names, descriptions, or notes across the entire app.
- **Straightforward Export**: Generate and share clean text/PDF statements without complicated graphic engines.

---

### 2. User Experience & Visual Design

#### Aesthetic Direction: Pure Clean Minimalist Ledger
- **No Charts**: Clean cards and readable list items with clear numbers.
- **Color Coding**:
  - Green for money owed to you ("They Owe Me").
  - Red for money you owe ("I Owe").
  - Distinctive colored circle avatars with white capital initials for each contact.
- **Tabs**:
  - **All** (all contacts with open balances)
  - **Favorites ⭐** (starred contacts)
  - **They Owe** (only contacts where you are owed money)
  - **I Owe** (only contacts where you owe money)
  - **Settled** (contacts with zero remaining balance)

#### Key User Flows:
1. **Home Screen**:
   - Top balance summary: 3 clear boxes (Total They Owe, Total I Owe, Net Balance).
   - Search bar: Real-time search across contacts, debts, and notes.
   - Filter tabs: All | Favorites | They Owe | I Owe | Settled.
   - Multi-Select Bar: Triggered via long-press or selection button. Provides quick-select buttons ("All", "First 5", "Last 5") and batch Delete with confirmation.
   - Contact List: Displays colored initials avatar, contact name, phone, favorite star icon, and net balance badge.
   - FAB: "+ Add Debt".

2. **Contact Detail Screen**:
   - Header with colored initials avatar, name, phone, and total balance.
   - Quick action buttons: "Add Debt", "Export PDF", "Settle All".
   - Search field for searching within this specific contact's ledger.
   - Debt Item Card:
     - Shows date, debt description, original amount, total paid, and remaining balance.
     - "+ Add Payment" button to log a partial repayment with amount, date, and note.
     - Simple expandable list of previous partial payments with delete button.
     - Attachment thumbnail preview if a receipt/photo was attached.

3. **Add Debt Dialog / Sheet**:
   - Contact picker: Select existing contact, pick from phone contacts (native picker), or enter name manually.
   - Type selector: "They Owe Me" or "I Owe".
   - Amount field with calculator icon: Tap calculator icon to open clean numerical keypad for addition, subtraction, multiplication, division.
   - Description and receipt photo attachment.
   - Recurring toggle: None, Weekly, Monthly (e.g. 1st of month), or Custom interval.

4. **Settings & Backup**:
   - Currency switcher (default: EGP, with USD, EUR, SAR, AED, GBP, etc.).
   - Local backup status with one-tap "Backup Now" and auto-retention keeping only the 3 latest backups.
   - Restore options: Restore from local backup file or Google Drive.

---

### 3. Architecture & Data Model

- **`ContactEntity`**: `id`, `name`, `phoneNumber`, `isFavorite: Boolean`, `notes`, `createdAt`.
- **`DebtTransactionEntity`**: `id`, `contactId`, `originalAmount: Double`, `type: DebtType` (`THEY_OWE_ME` / `I_OWE`), `description: String`, `date: Long`, `dueDate: Long?`, `imageUri: String?`, `isSettled: Boolean`, `recurringInterval: String?`.
- **`PaymentEntryEntity`**: `id`, `debtId: Long`, `contactId: Long`, `amount: Double`, `paymentDate: Long`, `note: String`.
- **`LocalBackupManager`**: Creates compact JSON backups, automatically purges older backups to keep strictly the latest 3.
- **`DriveSyncManager` / SAF**: Handles cloud export/import and new-installation restoration.
- **`NativePdfGenerator`**: Built-in Android `android.graphics.pdf.PdfDocument` for clean, professional debt statements.

---

### Implementation Sequence

1. Platform metadata (`metadata.json`) & strings (`strings.xml`).
2. Room database entities, DAOs, and repository.
3. Lightweight utilities: Calculator engine, Initials color avatar generator, 3-backup FIFO cleaner, Native PDF statement maker.
4. Compose UI: Home screen with simple tabs, balance summary, multi-select bar, and search.
5. Add Debt sheet with calculator keypad and contact selector.
6. Contact Detail view with debt cards and child payment entries.
7. Settings screen with currency picker and local/cloud backup and restore.
8. Compilation and verification via `compile_applet`.
