# World Tech Calculator

**World Tech Calculator** is an Android utility app built with Kotlin, Jetpack Compose, and Material Design 3. It combines a basic and scientific calculator, 22 everyday conversion/financial/utility tools, an AI math and reasoning assistant, a multilingual translator, and dual local + cloud persistence across 19 languages.

## Features

- **Calculator**: Basic and scientific modes with DEG/RAD trigonometry, `Ans` memory, live expression preview, adjustable decimal precision, and optional grouped number formatting.
- **22 Specialized Tools**:
  - **Unit Converters (13)**: Length, Area, Volume, Mass, Time, Data (SI & IEC), Temperature, Currency (manual exchange rate), Speed, Pressure, Energy, Power, and Fuel Consumption.
  - **Finance (4)**: Loan amortization calculator, Tax (add/extract), Tip & bill splitter, and Discount calculator.
  - **Utilities (5)**: Percentage calculator, Date difference & offset calculator, Number base converter (BIN/OCT/DEC/HEX), BMI calculator, and Offline Math & Science Formulas.
- **AI Assistant**: Multi-conversation chat with reasoning modes (Auto, Quick Answer, Deep Thinking, Deep Research, Expert), camera/image/PDF attachment analysis, voice input, text-to-speech, personalization preferences & memory notes, and an offline math solver fallback.
- **Multilingual Translator & Localization**: Full UI localized across English plus 18 additional languages (`aa`, `am`, `ar`, `de`, `es`, `fr`, `hi`, `id`, `it`, `ja`, `ko`, `om`, `pt`, `ru`, `so`, `ti`, `tr`, `zh-rCN`), with RTL support for Arabic, offline translation caching, and a bundled offline phrasebook.
- **History & Export**: Searchable/filterable calculation history synced to Cloud Firestore when signed in or stored locally with Room when offline, plus CSV export via `FileProvider`.
- **Guest/Offline Mode & Google Sign-In**: Works offline with Room storage and an optional 24-hour offline AI trial, or sign in with Google via Android Credential Manager for cloud sync across devices.
- **Notifications & Legal**: Optional daily reminder notifications, in-app feedback dialog, Privacy Policy, Data & Permissions summary, and Copyright & Terms.

## Architecture & Tech Stack

- **UI**: Kotlin, Jetpack Compose, Material Design 3, adaptive layouts, centralized theme (`ui/theme/`).
- **State & Concurrency**: MVVM (`WorldtechCalcViewModel`, `AiChatController`), Kotlin Coroutines, `StateFlow`, and `collectAsStateWithLifecycle()`.
- **Cloud Backend**:
  - Firebase Authentication (Google Sign-In via Jetpack Credential Manager).
  - Cloud Firestore (named database configured via `R.string.firestore_database_id` in `app/src/main/res/values/firebase_applet_config.xml`).
  - Firebase App Check (Debug provider in debug builds, reCAPTCHA Enterprise provider in release builds).
  - Firebase AI Logic (`Firebase.ai`) for cloud AI assistance and translation.
- **Local Persistence**:
  - Room (`world_tech_calc_offline.db`, schema v2 with `MIGRATION_1_2`) for offline calculations, translation cache, AI conversations, messages, and AI preferences.
  - `SharedPreferences` (`AppPreferencesManager`, `LanguageManager`, `OfflineTrialManager`) for client-side settings and trial state.

## Database Schema

### Cloud Firestore (`firestore.rules` & `firebase-blueprint.json`)

All collections are isolated per authenticated user (`request.auth.uid == userId`) with server timestamps and strict field/type/size validation:

| Path | Entity | Purpose |
| --- | --- | --- |
| `/users/{userId}` | `UserProfile` | Appearance mode, default currency (`^[A-Z]{3}$`), angle unit (`DEG`/`RAD`), language code, timestamps. |
| `/users/{userId}/calculations/{calcId}` | `CalculationRecord` | Calculation, conversion, finance, utility, and saved AI history entries. |
| `/users/{userId}/aiSettings/preferences` | `AiUserPreferences` | Selected AI model, default reasoning mode, response length/style, toggles, and memory notes (max 30). |
| `/users/{userId}/conversations/{convId}` | `AiConversationRecord` | AI chat thread metadata (title, mode, archived flag, timestamps). |
| `/users/{userId}/conversations/{convId}/messages/{msgId}` | `AiMessageRecord` | Ordered chat messages with citations, executed code blocks, attachments, and verification notes. |

### Local Room Database (`AppDatabase.kt`)

- `local_calculations` — offline calculation history (`LocalCalculationDao`).
- `translation_cache` — cached translations with deduplicated updates (`TranslationCacheDao`).
- `ai_conversations`, `ai_messages`, `ai_preferences` — local AI chat history and personalization (`AiChatDao`), including transactional conversation deletion helpers.

## Security & Configuration

- **No hardcoded secrets**: Optional third-party API keys (e.g., `OPENAI_API_KEY` for optional OpenAI model choices) are configured via `.env` / Secrets management and exposed through `BuildConfig` (see `.env.example`). Firebase AI Logic uses App Check and does not require a client-side `GEMINI_API_KEY`.
- **Zero-trust Firestore rules**: Global default-deny; every read, write, list, and delete requires authentication and ownership matching `request.auth.uid`.
- **Least-privilege permissions**: Uses Android Photo Picker and Storage Access Framework (no broad storage permissions); requests `CAMERA`, `RECORD_AUDIO`, and `POST_NOTIFICATIONS` only when the user triggers those features.

## Project Structure

```text
app/src/main/java/com/worldtech/
├── MainActivity.kt              # Entry point, App Check init, Auth/Guest gating
├── data/
│   ├── ai/                      # AI model routing, services, codecs & parser
│   ├── firebase/                # Firestore repositories, App Check & error logging
│   ├── local/                   # Room database, entities, DAOs & migrations
│   └── model/                   # Firestore models & tool catalog
├── domain/
│   ├── conversions/             # Unit conversion engine
│   ├── finance/                 # Loan, tax, tip & discount engines
│   ├── math/                    # Expression parser & evaluator
│   ├── offline/                 # Offline AI solver & formula/phrasebook catalogs
│   └── utilities/               # Percentage, date, base & BMI engines
├── ui/
│   ├── auth/                    # Google Sign-In screen & Credential Manager helper
│   ├── navigation/              # Adaptive app shell (NavigationBar / NavigationRail)
│   ├── screens/                 # Calculator, Tools, AI, Translator, History, Support, Settings
│   ├── state/                   # WorldtechCalcViewModel & AiChatController
│   └── theme/                   # Material 3 colors, typography & shapes
└── util/                        # Preferences, language, network, notifications & voice helpers
```

## Build & Verification

- **Compile Android app**:
  ```bash
  ./gradlew :app:compileDebugKotlin
  ```
- **Run unit & Robolectric tests**:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Run Firestore security rules tests** (requires Node.js and Firebase CLI with the single-database emulator configured in `firebase.json` on port `8085`):
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
