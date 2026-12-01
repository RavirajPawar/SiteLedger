# SiteLedger — PRD & Technical Spec

## 1. Launch, Auth & Data Flow

```mermaid
flowchart TD
    LAUNCH[App Launch] --> AUTH{Firebase Session<br/>Active?}
    AUTH -->|No| LOGIN[Login Screen<br/>Admin-Provided Email + Password]
    LOGIN -->|Success| DASH[Projects Dashboard]
    AUTH -->|Yes| BIO[Biometric / Phone Lock Prompt<br/>Fingerprint / Face / Device PIN]
    BIO -->|Verified| DASH
    BIO -->|Cancelled / Failed| LOCKED[Locked Screen<br/>Unlock or Sign Out]
    DASH --> LEDGER[Project Ledger & Insights]
    LEDGER --> REPO[SiteLedgerRepository]
    REPO -->|Real-time Sync + Offline Cache| FS[(Firebase Firestore<br/>Spark Free Tier)]
    REPO -->|Atomic Overwrite on Every Write| JSON[(Local Backup<br/>siteledger_backup.json)]
```

## 2. Authentication & Security Rules
- **Invite-Only Access:** Admin creates user accounts (Email + initial Password) directly in Firebase Authentication Console. No public registration flow in the app.
- **Persistent Session + Device Lock:**
    - First launch: User logs in with Email + initial Password.
    - Subsequent launches: Firebase session persists; app immediately prompts Android's system **BiometricPrompt** (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`) so users unlock with fingerprint, face, or phone PIN/pattern.
    - If the user has no device lock configured on their phone, fall back gracefully to requiring Firebase password login.
- **Account Management (in-app menu):**
    - **Change Password:** Requires current password (Firebase `reauthenticate`) + new password + confirm password.
    - **Forgot Password:** Optional "Send Reset Email" link on Login Screen using Firebase `sendPasswordResetEmail`.
    - **Sign Out:** Clears Firebase session and returns to Login Screen.
- **Firestore Security Rules:**
    - Require `request.auth != null` for all reads and writes on `projects` and `transactions`.

## 3. Data Schema (Firestore Collections + Local JSON Mirror)

### Collection: `projects` (`projects/{projectId}`)
| Field | Type | Notes |
|---|---|---|
| `id` | `String` | Firestore document ID (UUID) |
| `name` | `String` | e.g., `"Project A - Wakad Villa"` |
| `location` | `String` | Address text or Google Maps URL |
| `ownerName` | `String` | Primary owner name |
| `ownerPhones` | `List<String>` | One or more owner contact numbers |
| `status` | `ProjectStatus` | Enum: `IN_PROGRESS`, `ON_HOLD`, `COMPLETED` |
| `createdAt` | `Long` | Epoch millis |
| `updatedAt` | `Long` | Epoch millis (updated on project or transaction change) |

### Sub-collection: `transactions` (`projects/{projectId}/transactions/{txnId}`)
| Field | Type | Notes |
|---|---|---|
| `id` | `String` | Firestore document ID (UUID) |
| `projectId` | `String` | Parent project ID |
| `type` | `TransactionType` | Enum: `INCOME` (from owner) or `OUTGOING` (worker/material) |
| `amount` | `Double` | Positive numeric value in INR (`₹`) |
| `category` | `String` | e.g., `Owner Payment`, `Material`, `Labour`, `Transport`, `Misc` |
| `partyName` | `String` | Who paid or received (e.g., `"Ramesh Cement"`, `"Owner"`) |
| `paymentMode` | `PaymentMode` | Enum: `CASH`, `UPI`, `BANK_TRANSFER`, `CHEQUE` |
| `note` | `String` | Optional short description |
| `txnDate` | `Long` | Epoch millis (defaults to today, editable) |
| `createdAt` | `Long` | Epoch millis |

### Local JSON Backup Format (`siteledger_backup.json`)
Overwritten atomically on every write operation (`write .tmp -> rename`). Stored in app-private external documents directory and exportable via Android Share Sheet:

```json
{
  "schemaVersion": 1,
  "lastBackedUpAt": "2026-12-01T11:30:00+05:30",
  "projects": [
    {
      "id": "proj_01",
      "name": "Project A - Wakad Villa",
      "status": "IN_PROGRESS",
      "summary": { "totalIncome": 1500000.0, "totalOutgoing": 1120000.0, "netProfitLoss": 380000.0 },
      "transactions": [ ... ]
    }
  ]
}
```

## 4. UI Wireframes (Material 3)

```text
+-------------------------------+   +-------------------------------+   +-------------------------------+
|          SiteLedger           |   | SiteLedger    [Backup][Menu]  |   | <- Project A - Wakad   [Edit] |
|    Construction Cashbook      |   +-------------------------------+   +-------------------------------+
|                               |   | [All] [Active] [Hold] [Done]  |   | +---------------------------+ |
|  Email                        |   |                               |   | | Net Profit: +₹3,80,000    | |
|  [ contractor@site.com      ] |   | +---------------------------+ |   | | In: ₹15.0L  Out: ₹11.2L   | |
|                               |   | | Project A - Wakad Villa   | |   | +---------------------------+ |
|  Password                     |   | | [IN PROGRESS]  📍 Wakad   | |   | [All] [Outgoing] [Income]     |
|  [ ••••••••••••        (eye)] |   | | Owner: Mr. Patil (9822..) | |   |                               |
|                               |   | | Net: +₹3,80,000           | |   | -₹45,000  Material      Today |
|  [         Sign In          ] |   | | Updated: Today, 10:15 AM  | |   | Ramesh Cement • UPI           |
|                               |   | +---------------------------+ |   |-------------------------------|
|       Forgot Password?        |   |                               |   | -₹12,000  Labour    Yesterday |
|                               |   | +---------------------------+ |   | Mason Team • Cash             |
|  (Subsequent launches trigger |   | | Project B - Baner Duplex  | |   |-------------------------------|
|   OS Fingerprint / PIN lock)  |   | | [ON HOLD]      📍 Baner   | |   | +₹5,00,000 Owner Pay   Nov 28 |
|                               |   | | Owner: Mrs. Joshi         | |   | Mr. Patil • Bank Transfer     |
|                               |   | | Net: -₹1,10,000           | |   |                               |
|                               |   | +---------------------------+ |   |                    (+ Add)    |
+-------------------------------+   +-------------------------------+   +-------------------------------+
   1. Launch / Login Screen            2. Projects Dashboard               3. Project Ledger Screen
```

## 5. Core Interaction Rules
- **Launch Gate:** Unauthenticated -> `LoginScreen`. Authenticated -> `BiometricLockScreen` (auto-triggers Fingerprint/PIN prompt on launch) -> `ProjectsDashboardScreen`.
- **Top-Bar Menu (Dashboard):** Provides **Change Password**, **Backup & Share JSON**, and **Sign Out**.
- **Landing Page (Projects Dashboard):** Lists all projects sorted by `updatedAt DESC`. Filter chips for `All`, `In Progress`, `On Hold`, `Completed`. Tapping a location opens Google Maps; tapping an owner phone opens the dialer.
- **Create / Edit Project:** Collects Name, Location (text or Maps link), Owner Name, Owner Phone(s), and Status.
- **Project Ledger Screen:** Pinned **Financial Insights Card** (Total Income, Total Outgoing, Profit/Loss with color coding + visual spend bar), filter chips (`All`, `Outgoing`, `Income`), and chronological transaction list (`txnDate DESC`).
- **Add / Edit Transaction:** Defaults to `OUTGOING` with 1-tap category chips (`Material`, `Labour`, `Equipment`, `Transport`, `Sub-Contractor`, `Misc`). Saves to Firestore and immediately overwrites `siteledger_backup.json`.