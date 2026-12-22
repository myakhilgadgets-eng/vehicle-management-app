# Vehicle Care

All-in-one Android vehicle management app built with **Kotlin**, **Jetpack Compose**, and **Material 3**. Manage multiple vehicles, track fuel efficiency, monitor maintenance intervals, analyze total cost of ownership (TCO), securely store vehicle documents with renewal notifications, and run AI-powered diagnostics.

## Features

- **Garage Dashboard & Multi-Vehicle Management**
  - Switch between multiple vehicle profiles (Car, Bike, Truck, Scooter) across Petrol, Diesel, CNG, and EV fuel types.
  - At-a-glance cards for total expenses, monthly fuel spend, active reminders, and a live oil life & engine health gauge.
- **Fuel Consumption & Mileage Tracker**
  - Log fuel fill-ups (or EV charging sessions) with odometer readings, volume, price per unit, and auto-calculated totals.
  - Update odometer mileage directly and preview trip distance & economy before saving.
  - Custom Canvas efficiency trend line chart (with selectable data points and average baseline) and recent fill-up spend bar chart.
- **Maintenance & Service Tracking**
  - Record repairs and services with workshop details, parts/notes, odometer readings, and custom next distance (`+5,000` / `+10,000` / `+15,000 km`) and time (`3` / `6` / `12 months`) targets.
  - Distance- and date-based interval progress alerts with overdue/due-soon badges, quick "Log Completed" actions, `Snooze +7d`, and automatic next-cycle scheduling for recurring alerts.
- **Expense Tracker & Total Cost of Ownership (TCO)**
  - Quick-log shortcuts for **Insurance**, **Tolls**, **Parking**, and **Other** expenses with category presets and date picker.
  - Lifetime TCO breakdown including cost per km, monthly average, daily burn, category donut chart, and 6-month ownership spend bar chart.
  - Unified, searchable, filterable ledger combining operational expenses and service logs.
- **Secure Digital Document Wallet**
  - Store insurance policies, driver licenses, vehicle registrations, PUC certificates, and invoices.
  - Attach PDFs or photos via the system Document Picker (`OpenDocument`) and zero-permission Android Photo Picker (`PickVisualMedia`), copied into private internal app storage (`files/vault_docs/`) and opened securely via `FileProvider`.
  - Mask sensitive policy/license numbers, protect the wallet with a 4-digit SHA-256-hashed PIN lock, track expiry countdowns, renew documents, and schedule/trigger Android renewal notifications (`POST_NOTIFICATIONS` + `AlarmManager`).
- **AI Diagnostics Garage**
  - Health scans, 12-month cost forecasts, and symptom Q&A powered by the Gemini API (`Retrofit` + `Moshi`).
- **Data Export**
  - Export vehicles, expenses, and service history as a CSV via the Android share sheet.

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose (BOM 2024.09.00), Material 3, DM Sans typography |
| Architecture | MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) |
| Local Database | Room 2.7.0 (KSP) — vehicles, service records, reminders, expenses, documents |
| Networking | Retrofit 2.12.0, OkHttp, Moshi (KSP codegen) |
| Images | Coil Compose 2.7.0 |
| Notifications | `NotificationCompat`, `AlarmManager`, `BroadcastReceiver` |
| Secrets | Secrets Gradle Plugin (`.env` / `.env.example` → `BuildConfig`) |
| SDK | `minSdk 24` · `targetSdk 36` · `compileSdk 36` |

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # App entry point, edge-to-edge setup
├── data/
│   ├── AppDatabase.kt               # Room database definition
│   ├── Daos.kt                      # Room DAOs
│   ├── Models.kt                    # Entity models
│   ├── VehicleRepository.kt         # Repository wrapper over Room DAOs
│   └── GeminiService.kt             # Retrofit client & Gemini API prompts
├── notifications/
│   └── DocumentRenewalNotifier.kt   # Notification channel, scheduling & receiver
└── ui/
    ├── AppUI.kt                     # App shell, navigation bar, Dashboard, Vehicles, AI & Settings
    ├── VehicleViewModel.kt          # Shared state, analytics, TCO, intervals & wallet security
    ├── FuelTrackerScreen.kt         # Fuel & mileage tracker with Canvas charts
    ├── MaintenanceScreen.kt         # Service logs & interval alert tracking
    ├── MaintenanceDialogs.kt        # Add service/repair & reminder dialogs
    ├── ExpenseTrackerScreen.kt      # Expense tracker & TCO analytics
    ├── ExpenseDialogs.kt            # Add expense dialog with category presets
    ├── DocumentWalletScreen.kt      # PIN-locked document wallet & expiry alerts
    ├── DocumentWalletDialogs.kt     # Add/renew, preview, PIN setup & FileProvider helpers
    └── theme/                       # Material 3 colors, shapes & DM Sans typography
```

## Setup & Running Locally

1. **Clone the repository**
   ```bash
   git clone <your-repo-url>
   cd <repo-folder>
   ```
2. **Configure environment variables (optional, for AI Garage)**
   - Copy `.env.example` to `.env`:
     ```bash
     cp .env.example .env
     ```
   - Set your Gemini API key in `.env`:
     ```env
     GEMINI_API_KEY=your_api_key_here
     ```
   - `.env` is ignored by Git (`.gitignore`) and injected at build time into `BuildConfig.GEMINI_API_KEY` via the Secrets Gradle Plugin.
3. **Open in Android Studio**
   - Open the project folder in Android Studio (AGP `9.1.1`, Java 11).
   - Sync Gradle and run on an emulator or physical Android device (API 24+).
4. **Build from the command line**
   ```bash
   ./gradlew assembleDebug
   ```

## Permissions

- `INTERNET` — Used by the AI Diagnostics Garage to call the Gemini API.
- `POST_NOTIFICATIONS` — Requested at runtime on Android 13+ for document renewal notifications.
- No broad storage permissions are requested; document and photo attachments use Android's Storage Access Framework (`OpenDocument`) and Photo Picker (`PickVisualMedia`).

## Data & Sample Content

All garage records (vehicles, fuel fill-ups, service logs, expenses, reminders, and documents) are stored offline on-device in Room (`vehicle_care_database`). On first launch with an empty database, sample vehicles and records are seeded automatically so the dashboard and charts are populated immediately.
