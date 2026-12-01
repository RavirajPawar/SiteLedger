# Project Rules: SiteLedger

@./docs/PRD_SPEC.md

## Hard Constraints
- App Name: **SiteLedger** | Package: `com.siteledger.app`
- Language & UI: **Kotlin + Jetpack Compose + Material 3** only. No XML layouts.
- Cloud Database: **Firebase Cloud Firestore** (Spark Free Tier) via Firebase BoM, with offline persistence enabled.
- Authentication: **Firebase Authentication** (Email/Password only, invite-only — NEVER build a public Sign-Up screen). Support in-app **Change Password** (with current password re-authentication) and **Sign Out**.
- App Lock: Use **`androidx.biometric:biometric`** with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` (fingerprint / face / phone PIN). Once logged in, every app launch unlocks via device biometric/PIN instead of re-entering email/password.
- Local Backup: On EVERY write operation (create/update/delete project or transaction), atomically overwrite a single human-readable, pretty-printed JSON file (`siteledger_backup.json`) in app-private external documents dir using `kotlinx.serialization`, exposed via `FileProvider` Share Sheet.
- Architecture: Unidirectional Data Flow (`Repository` -> `ViewModel` -> `StateFlow` -> Compose UI).
- Dependency Injection: Lightweight manual DI via `SiteLedgerApplication` + `ViewModelProvider.Factory`. Do NOT add Hilt or Dagger.
- Currency & Locale: Indian Rupee (`₹`) with Indian numbering format (`en-IN`, e.g., `₹1,25,000`).

## Coding Style & Workflow
- Keep packages clean and modular: `auth/`, `data/model/`, `data/remote/`, `data/backup/`, `data/repository/`, `ui/theme/`, `ui/auth/`, `ui/projects/`, `ui/ledger/`, `ui/components/`.
- Follow Material 3 industry UX standards: clear visual hierarchy, color-coded finance states (Income = Green, Outgoing = Red, Net Profit = Green, Net Loss = Red), empty states, loading states, and confirmation dialogs for destructive actions.
- Only implement the specific task(s) requested from `docs/TASKS.md`. Do not add unrequested features.
- After completing a task, check off its box in `docs/TASKS.md` and run `./gradlew assembleDebug` to verify zero compile errors.