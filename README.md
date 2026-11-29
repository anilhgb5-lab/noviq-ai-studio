# NOVIQ AI Studio

NOVIQ AI Studio is an early-stage project for creating short videos from text prompts and images, with optional Hindi or English voiceovers, optional captions, and MP4 export.

## Planned MVP
- Android-first experience.
- Text prompt and image-based video projects.
- Optional Hindi and English narration.
- Optional captions: users can switch captions on or off for each video.
- Vertical 9:16 video output.
- Background rendering with progress tracking.
- Secure MP4 preview and export.

## Project status
This repository currently contains the initial product architecture and launch plan. It is **not yet a deployed or working video-generation service**. The next milestone is a small end-to-end prototype: one short vertical video with selectable narration and captions, plus MP4 export.

## Documentation
- [MVP architecture](docs/architecture.md)
- [Launch checklist](docs/launch-checklist.md)

## Important
Generation depends on external AI, voice, and media-processing providers. Their pricing, commercial-use terms, regional availability, and capacity must be validated before launch. Unlimited generation cannot be promised until sustainable provider capacity and server-side usage controls are in place.

Never commit API keys, passwords, signing keys, or other secrets to this repository.
