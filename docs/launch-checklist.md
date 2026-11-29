# NOVIQ AI Studio — Launch Checklist

## Phase 1 — Working prototype
- [ ] Confirm product name, icon, and basic screen flow.
- [ ] Create Android project with Kotlin and Jetpack Compose.
- [ ] Add project form: prompt, language, voiceover on/off, duration, aspect ratio, captions on/off, image upload.
- [ ] Make captions optional; confirm that switching them off produces a video with no burned-in subtitles.
- [ ] Build authenticated API and project/job database.
- [ ] Add private media upload and download.
- [ ] Add durable queue and background worker.
- [ ] Render one 9:16, 720p sample with optional narration and optional captions.
- [ ] Show job progress, retry state, preview, and MP4 export.
- [ ] Test on a real Android phone and slow network.

## Phase 2 — Safe beta
- [ ] Add sign-in, account deletion, and project deletion.
- [ ] Add request validation, file-size limits, rate limits, and abuse protection.
- [ ] Add worker retries, idempotency, timeouts, and failed-job recovery.
- [ ] Measure generation time and provider cost for every job.
- [ ] Add usage quotas and a clear remaining-credit display.
- [ ] Test Hindi and English pronunciation, subtitle timing when enabled, and output with captions disabled.
- [ ] Review all AI/media provider commercial-use and redistribution terms.
- [ ] Publish privacy policy, terms, and support contact.

## Phase 3 — Payments and public launch
- [ ] Integrate Google Play Billing.
- [ ] Verify purchase tokens on the backend.
- [ ] Grant and revoke entitlements based on verified subscription state.
- [ ] Test purchase, restore, cancellation, renewal, and refund cases.
- [ ] Set free-tier limits and paid-plan quotas based on measured costs.
- [ ] Add monitoring, error alerts, backups, and incident procedures.
- [ ] Complete Google Play data-safety and app-content declarations.
- [ ] Run closed testing before production release.

## Launch principles
- Do not promise unlimited generation until capacity, provider terms, and cost controls support it.
- Do not place API keys, signing secrets, or service credentials in source control.
- Start with one dependable end-to-end workflow; expand after real-user testing.
