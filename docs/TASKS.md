# SiteLedger — Task Tracker

## Phase 1: Project Setup, Models & Local JSON Backup
- [x] **T1.1** Configure Gradle dependencies: Firebase BoM (`firebase-firestore`, `firebase-auth`), `kotlinx-serialization-json`, `androidx.biometric:biometric`, Material 3, Compose Navigation, Material Icons Extended, Lifecycle ViewModel.
- [x] **T1.2** Create serializable data models (`Project`, `ProjectStatus`, `Transaction`, `TransactionType`, `PaymentMode`, `ProjectFinancialSummary`, `BackupSnapshot`) and INR currency/date formatting utilities (`en-IN`).
- [x] **T1.3** Build `LocalJsonBackupManager` that atomically writes/overwrites pretty-printed `siteledger_backup.json` (`write .tmp -> rename`) in app-private external documents dir, configures `FileProvider` for sharing, and exposes last backup timestamp.

## Phase 2: Auth, Biometric Lock & Launch Flow
- [ ] **T2.1** Build `AuthRepository` wrapping Firebase Auth (`signInWithEmailAndPassword`, `changePassword` with `EmailAuthProvider` re-authentication, `sendPasswordResetEmail`, `signOut`, and `currentUser` state) and `AuthViewModel`.
- [ ] **T2.2** Build `BiometricAuthManager` using `androidx.biometric.BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`) with graceful fallback when device lock is not set.
- [ ] **T2.3** Build `LoginScreen` (invite-only Email/Password + Forgot Password), `BiometricLockScreen` (auto-prompts fingerprint/PIN on app launch when already signed in), and `ChangePasswordDialog`.

## Phase 3: Firestore Repository & ViewModels
- [ ] **T3.1** Build `FirestoreDataSource` with offline persistence enabled and real-time `callbackFlow` listeners for `projects` and per-project `transactions`.
- [ ] **T3.2** Build `SiteLedgerRepository` coordinating Firestore CRUD + automatic `LocalJsonBackupManager.writeBackup(...)` after every write operation.
- [ ] **T3.3** Create `SiteLedgerApplication`, `ProjectsViewModel`, and `ProjectDetailViewModel` exposing `StateFlow` UI states (loading, data, financial totals, error/backup status).

## Phase 4: Projects Dashboard UI
- [ ] **T4.1** Setup Material 3 theme (slate/navy primary, emerald green income, crimson red outgoing) and Compose Navigation graph (`Login` -> `BiometricLock` -> `Dashboard` -> `ProjectDetail`).
- [ ] **T4.2** Build `ProjectsDashboardScreen` with status filter chips (`All`, `In Progress`, `On Hold`, `Completed`), project cards (metadata + live Net P&L badge + quick Map/Call intents), empty state, and top-bar menu (`Change Password`, `Backup Status & Share`, `Sign Out`).
- [ ] **T4.3** Build `AddEditProjectSheet` to create/update project metadata and status.

## Phase 5: Transactions, Insights & Polish
- [ ] **T5.1** Build `ProjectDetailScreen` with pinned Financial Insights Card (Total Income, Total Outgoing, Net Profit/Loss, visual spend bar) and transaction filter chips (`All`, `Outgoing`, `Income`).
- [ ] **T5.2** Build `AddEditTransactionSheet` defaulting to `OUTGOING` with 1-tap category chips, payment mode selector, date picker, and validation.
- [ ] **T5.3** Add transaction edit & delete (with confirmation dialog), ensuring every write updates `project.updatedAt` and refreshes `siteledger_backup.json`.
- [ ] **T5.4** Add search bar on Projects & Transactions, Backup Inspector dialog (last backup time, file size, Share JSON button), and document production Firestore Security Rules (`request.auth != null`).