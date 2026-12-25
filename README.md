# NOVIQ — Universal AI Utility OS

**Think Beyond. Discover More.**  
**One App. Infinite Possibilities.**

A free-first, global, intelligent utility ecosystem designed to help people think, create, calculate, communicate, organize, learn, and get things done.

## Current status
This branch establishes the product charter, architecture, Universal Capability Protocol (UCP), and an Android starter shell. It is a foundation—not a finished app. Core utilities and automated tests will be implemented incrementally.

## Principles
- Universal across languages, regions, professions, and everyday needs
- Intelligent: understands user intent
- Action-oriented: plans and executes permitted tasks
- Accessible: free core utilities and offline-first design
- Privacy-first: user-controlled data and transparent permissions

## Project docs
- [Founding Charter](docs/FOUNDING_CHARTER.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Universal Capability Protocol](docs/UCP_SPEC.md)
- [MVP Scope](docs/MVP_SCOPE.md)
- [Roadmap](docs/ROADMAP.md)

## Android starter
Kotlin + Jetpack Compose + Material 3. Initial build is a lightweight app shell; AI providers are intentionally not hardwired. Basic utilities should work without a paid API.

## Safety promise
NOVIQ must ask before sending messages, making purchases/bookings, uploading sensitive files, or changing external records. It must never claim an action succeeded unless a tool reports success.

## Development
Work on `universal-utility-os`. Keep `main` and existing NOVIQ creator work separate. Do not merge or overwrite branches without explicit review.