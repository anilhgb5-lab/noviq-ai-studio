# NOVIQ AI Studio — MVP Architecture

## Product goal
A beginner-friendly video creation app that turns a text prompt or uploaded image(s) into a short vertical video with optional Hindi or English voiceover, optional captions, and an MP4 export.

## MVP scope
1. Android client: Kotlin + Jetpack Compose.
2. Project inputs: text prompt, optional image uploads, language, voice, duration, aspect ratio, and a captions on/off control.
3. Backend API: authentication, project management, job submission, job status, and signed download links.
4. Asynchronous processing: a queue and worker handle script preparation, optional narration, visual generation/assembly, optional caption rendering, and MP4 rendering.
5. Output: private object storage with short-lived signed download URLs.
6. Usage controls: free-tier limits and paid plans enforced by the backend.

## Creator controls
- Captions are optional. Provide a clear **Add captions** toggle; users can generate a video with captions enabled or disabled.
- Do not force subtitles into the final video when captions are switched off.
- When captions are enabled, offer readable defaults and allow language/style customization in a later iteration.
- Voiceover should also be independently configurable so users can choose video with visuals only, narration only where applicable, or narration plus captions.
- Show the selected options in the project summary before the user starts generation.

## High-level flow
1. User creates a project and chooses text or image input, language, voiceover settings, and whether to add captions.
2. App uploads source images to private storage and submits a render job with the selected options.
3. API validates the request, checks quota, records the job, and queues it.
4. Worker processes only the requested stages; caption generation/rendering is skipped when captions are disabled.
5. Finished MP4 is stored privately.
6. App polls or receives job status and obtains a temporary download URL.

## Suggested service boundaries
- Android app: UI, local draft state, upload progress, job progress, playback, export/share.
- API service: identity, authorization, project/job records, quotas, billing verification.
- Queue: durable background work; rendering must not run inside a short-lived HTTP request.
- Worker: provider orchestration, audio/video composition, conditional subtitle generation/rendering, retries, and cleanup.
- Database: users, projects, jobs, assets, subscriptions, entitlements, and usage events.
- Object storage: private source and output media; signed URLs only.

## Job states
`queued` → `validating` → `generating_script` → optional `generating_voice` → `assembling_video` → optional `rendering_captions` → `completed`.
Failures should end in `failed` with a safe user-facing message. Workers should support bounded retries and idempotency.

## Billing and quotas
- Use Google Play Billing for Android subscriptions or credit packs.
- Verify purchase tokens on the backend with Google Play before granting entitlements.
- Enforce limits server-side; never trust a client-supplied plan or remaining-credit count.
- Track provider costs per job and set per-user, per-day, and per-month limits.
- Do not advertise unlimited generation until provider contracts, capacity, and abuse controls make it economically and operationally sustainable.

## Security and privacy
- Keep provider API keys only on the server; never bundle secrets in the Android app or repository.
- Require authenticated access to projects and assets.
- Store media privately and use expiring signed URLs.
- Validate file type, size, duration, and request parameters.
- Provide a way to delete projects and associated media.
- Publish clear privacy, retention, and AI-generated-content disclosures before launch.

## First demo
Build one reliable 9:16, 720p short-video path with a short Hindi/English narration, an optional captions toggle, one or more still images, and MP4 export. Verify that captions are genuinely absent when switched off. Add more generation modes only after this path works end to end.

## Important implementation note
This repository currently contains planning material, not a deployed application. No backend, AI provider, billing, or rendering service is live yet. Select providers only after checking pricing, commercial-use rights, regional availability, and output quality.
