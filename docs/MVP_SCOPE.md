# NOVIQ MVP Scope

## First 12 capabilities
1. Universal command input (text-first)
2. Calculator
3. Unit converter
4. Currency conversion with source and timestamp; offline rates marked as stale/last-known
5. PDF viewing and basic page operations
6. OCR / image-to-text
7. Translation
8. Notes
9. Reminders and task list
10. Manual expense tracker
11. QR / barcode scanner
12. Document generator with PDF export

## Acceptance criteria
- Utilities work independently of AI.
- Basic tools are available offline where feasible.
- Command routing supports a defined list of tasks and gives a clear fallback for unsupported requests.
- File workflows preserve originals unless the user explicitly replaces them.
- Network-dependent features disclose their requirement and data handling.
- No paid API is required for the basic utility set.
- UI has loading, empty, success, error, and cancellation states.
- Build and tests run on supported Android versions and lower-memory devices.
- No consequential external action occurs without user approval.

## Not in first MVP
- Custom Android launcher or operating-system image
- Arbitrary AI-generated device/shell command execution
- Automatic bank, government, messaging, or booking access without approved APIs and consent
- Hundreds of incomplete utilities
- Claims that generated health, legal, or financial content is professional advice