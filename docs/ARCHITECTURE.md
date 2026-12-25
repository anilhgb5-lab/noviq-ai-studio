# NOVIQ Architecture

## High-level layers

```text
Android App (Compose)
  Home / Universal Command / Capability Catalog / Task History / Files / Settings
       ↓
NOVIQ Core
  Intent Router → Task Planner → Capability Registry (UCP)
  Policy & Permission Gate → Workflow Executor → Result Composer
       ↓
Capabilities
  Calculator, Unit Conversion, Notes, Reminders, QR, PDF, OCR,
  Translation, Expense Tracking, Document Generation, future integrations
       ↓
Platform adapters
  Room, DataStore, WorkManager, Storage Access Framework,
  optional on-device AI adapter, optional cloud AI adapter
```

## Design rules
- Begin as a single Android app module with clear package boundaries; split Gradle modules only when justified.
- Deterministic utilities own exact calculations and file transformations. AI may interpret, plan, and route, but should not replace validated computation.
- AI provider integration must be behind an interface; no vendor lock-in in the core.
- Core utilities should not require account creation or paid inference.
- Use Android's Storage Access Framework and share intents for user-controlled file access.
- Make task progress, cancellation, partial success, and errors explicit.
- Treat external capability results as untrusted data and validate them.

## Android stack
- Kotlin, Jetpack Compose, Material 3
- MVVM / unidirectional state flow
- Coroutines + Flow
- Room for structured local data; DataStore for preferences
- WorkManager for durable background tasks
- Navigation Compose
- JUnit and Compose UI tests
- OCR library selected after offline, privacy, accuracy, and size evaluation

## AI strategy
Start with rule-based routing for known MVP commands and a provider-neutral AI adapter as a later increment. Large on-device models may be unsuitable for lower-memory phones; test device requirements before making them mandatory. Cloud AI is optional and must disclose what content is sent.