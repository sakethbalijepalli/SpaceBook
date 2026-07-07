# Open Questions — SpaceBook India

## OQ-001: Photo Upload / Presigned URLs (MEDIUM-HIGH risk)

**Status:** ✅ IMPLEMENTED (AWS S3 presigned URLs) + ✅ images **and videos** with server-side limits
and a public gallery (user-approved).
- `POST /uploads/presign` (auth required) issues a presigned PUT for images (`image/jpeg|png|webp`,
  5 MB) and videos (`video/mp4|webm|quicktime`, 50 MB) under `spaces/{userId}/{uuid}.{ext}`.
  `S3Presigner` is a conditional bean (bucket+region set); unconfigured → 503. Creds via env (`AWS_*`).
- **Server-side enforcement**: `presignUpload` rejects a declared `contentLength` over the per-kind
  cap (400) and binds `.contentLength()` into the signed PUT; `SpaceDto.photos` carries
  `@Size(max=15)` (combined images+videos) enforced on create/update.
- Frontend: `uploadsApi` + `PhotoUploader` (image/video multi-select, video previews, cover is
  image-only), `MediaGallery` on the detail page plays videos, CSP gains `media-src`. Media kind is
  `photo.kind` or derived via `isVideoUrl`. Mock mode uses local object URLs.
- **Residual:** media kind is derived from the URL extension (not persisted — a `space_photos`
  column could be added later); no per-user storage quota; byte-exact S3 enforcement relies on the
  bound content-length (the declared size is trusted up to the cap; true enforcement would need
  presigned POST, not cleanly supported by AWS Java SDK v2).

**What's needed:**
- `POST /upload/presign` endpoint (new dep: AWS SDK or Cloudflare R2 SDK)
- Presigned URL allows frontend to upload directly to S3/R2 (avoids sending binary through the API server)
- After upload, frontend stores URL in `Space.coverPhotoUrl` / `Space.photoUrls` via `PUT /spaces/{id}`
- File type validation: only JPEG/PNG, max 5 MB each, max 10 photos (enforced server-side on the presign request by checking content-type + size headers in the signed policy)

**Current state:**
- `Space` entity already has `coverPhotoUrl` (String) and `photoUrls` (ElementCollection `space_photos` table)
- Frontend wizard (`DetailsStep`) has placeholder UI: dashed border "Click to upload" — no real file picker wired
- `SpaceDto` already includes `photos: string[]` in the FE `Space` type

**Decision required:**
- Which cloud provider: AWS S3 or Cloudflare R2?
- Bucket name, region, and credentials must be provided before any code is written
- Risk level: MEDIUM for the presign endpoint alone, HIGH when combined with the external service integration (credential leak surface, upload content security)

---

## OQ-002: Admin Approval + Audit Log (HIGH risk)

**Status:** ✅ IMPLEMENTED (full-stack, user sign-off recorded).
- V3 migration adds `spaces.is_approved` (existing rows grandfathered TRUE; new listings FALSE)
  and an `audit_log` table. Public search gated on `approved = true`.
- `AdminController` (`/admin/spaces/pending`, `/admin/spaces/{id}/approve`, `/admin/audit-log`)
  gated by `@PreAuthorize("hasRole('ADMIN')")` + a `/admin/**` URL rule (`@EnableMethodSecurity`).
  Approve writes an `APPROVE_SPACE` audit entry. `DataInitializer` seeds an admin user.
- Frontend: `/admin` dashboard behind `AuthGuard role="admin"`, admin nav link, `useAdmin` hooks.
- Tests: `AdminServiceTest` + `AdminSecurityTest` (HOST/GUEST → 403).
- **Residuals:** (a) public `getById` is intentionally left open so a host can preview their own
  pending listing — revisit if pending listings should be fully hidden; (b) `audit_log` omits the
  `payload`/`ip_address` columns from specs.md (lean subset); (c) item 5 below (admin-cancellation
  actor) is now buildable since the admin role exists.

**What's needed:**
1. **Schema migration:** Add `is_approved BOOLEAN NOT NULL DEFAULT FALSE` to `spaces` table (Flyway)
2. **Search filter:** `SpaceRepository.search` must add `AND s.isApproved = true` to prevent unapproved spaces appearing in public search
3. **Admin endpoints (HIGH risk — admin-only):**
   - `GET /admin/spaces/pending` — list spaces awaiting approval (`isActive = true AND isApproved = false`)
   - `PUT /admin/spaces/{id}/approve` — set `isApproved = true`
   - `GET /admin/audit-log` — reads the `audit_log` table (defined in specs.md, append-only)
4. **Frontend:** Admin dashboard at `/admin` (new page, new AuthGuard role check for `admin`)
5. **Role enforcement:** Spring Security must reject non-admin callers at the `@PreAuthorize("hasRole('admin')")` level (currently all auth'd requests hit `.anyRequest().authenticated()` — role checks must be added)

**Current state:**
- `Space` entity has NO `isApproved` field — all active spaces are shown publicly
- `SpaceService.search` filters only on `s.active = true`; no approval gate exists
- `UserRole.ADMIN` enum value exists in the backend; no admin-specific security rule enforced anywhere
- FE `Space` type has `isApproved: boolean` — this is set to `false` for mock-created spaces but the field doesn't exist in the DB

**Risk note:** Mistakenly exposing the approval endpoint to non-admin users would allow anyone to approve spaces. This requires a careful `@PreAuthorize` + integration test before shipping. Do NOT build until a human confirms the security design.

---

## OQ-003: Razorpay Payment Integration (CRITICAL — human only)

**Status:** ✅ SCAFFOLDED for test mode (mock fallback retained).
- Added `com.razorpay:razorpay-java`. `RazorpayOrderService.createOrder` creates a real order when
  `spacebook.razorpay.key-id`+`key-secret` are set (use `rzp_test_*`), else returns an
  `order_mock_…` id; any SDK failure logs and falls back to a mock id so booking creation never
  breaks. `BookingService.createBooking` now calls the service.
- Frontend: checkout requires `NEXT_PUBLIC_RAZORPAY_KEY_ID`; without it, real (non-mock) mode shows
  a "payments not configured" message instead of opening checkout with a placeholder key. Documented
  in `.env.local.example`.
- **Residual:** real order creation needs a Razorpay **test secret** in the backend env; end-to-end
  test-mode payment + the webhook capture path still require human verification with live test keys.

**What's needed:**
- `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET` environment variables
- Frontend Razorpay checkout SDK loaded from CDN (`https://checkout.razorpay.com/v1/checkout.js`)
- Webhook secret for HMAC verification already expected at `spacebook.razorpay.webhook-secret` in `application.properties`

**Current state:**
- `BookingService.createBooking` creates a Razorpay order (mock returns a fake `order_mock` ID)
- `WebhookService` handles `payment.captured` and `payment.failed` events with HMAC verification
- Frontend booking flow mocks the Razorpay window and immediately calls `/bookings/{id}/confirm`

**Risk note:** CRITICAL — payment processing. Requires human setup and production testing.

---

## OQ-004: Deferred CodeRabbit Review Findings (architectural / HIGH-risk)

**Status:** Surfaced by CodeRabbit on PR #1. The 24 low-risk findings were fixed and pushed
(commit `fix: address CodeRabbit review findings`). The 8 below are architecturally significant
or HIGH-risk per AGENTS.md and are **held for human decision** — not auto-applied.

### Payment-webhook integrity (HIGH — pairs with OQ-003)
1. **Atomic webhook idempotency** (`WebhookService.handlePaymentCaptured`): the read/check/save path
   is not atomic, so two concurrent `payment.captured` deliveries can both observe `PENDING` and both
   confirm + notify. Fix needs a pessimistic-lock query
   (`@Lock(PESSIMISTIC_WRITE)` `findByRazorpayOrderIdForUpdate`) used inside the transaction.
2. **Unique constraint on `razorpay_order_id`** (`BookingRepository` / `Booking` entity): the column is
   plain nullable; duplicate rows would make `findByRazorpayOrderId` throw
   `IncorrectResultSizeDataAccessException`. Needs a DB-level unique constraint = **Flyway migration**
   (MEDIUM: DB migration). Best done together with #1.

### Auth / session boundary (HIGH)
3. **CSRF boundary for cookie auth** (`JwtAuthenticationFilter`): `sb_access_token` is accepted from a
   cookie while CSRF is disabled and the cookie can be `SameSite=None`. State-changing endpoints need
   CSRF/origin validation, or browser mutations should use the `Authorization` header. Requires a
   deliberate auth-design decision.
4. **Firebase Admin init gating** (`FirebaseConfig`): init is gated on `spacebook.firebase.project-id`
   alone, so when only `FIREBASE_SERVICE_ACCOUNT_JSON`/ADC credentials are present, no default
   `FirebaseApp` is created and `FirebaseAuth.getInstance()` fails at runtime. Needs credential-aware
   gating, verified against real Firebase config.

### Booking/notification semantics (MEDIUM)
5. **Admin cancellation attribution** (`BookingService`): `isGuest ? CANCELLED_GUEST : CANCELLED_HOST`
   collapses admin-initiated cancellations into `CANCELLED_HOST`, mis-stating the actor for
   refund/reporting. Needs an explicit admin status or a cancellation-actor field — **tied to OQ-002**
   (admin role not yet implemented, so currently latent).
6. **Notify after commit** (`BookingService.cancel`): `notifyBookingCancelled(ctx)` runs inside the
   `@Transactional` method, so a rollback after dispatch could send a cancellation email/SMS for a
   booking that stayed unchanged. Move to an `AFTER_COMMIT` event / `TransactionSynchronization`.

### Review eligibility (MEDIUM)
7. **Server-authoritative review gate** (`bookings/[id]/page.tsx`): review eligibility is gated only on
   booking status + `ReviewForm`'s local `submitted` flag, so the form reappears after refresh and
   invites a duplicate review. Needs a booking-level `hasReview`/`reviewId` field from the backend and
   `canReview` derived from it (backend contract change).

### Mock fidelity (LOW risk, but ripple-prone — not "small")
8. **Mock host identity** (`api.ts`): `verifyFirebaseToken()` returns `mock-user-1` while seeded
   listings use `u-002`/`u-003` and `getMySpaces()` doesn't filter by host, so the mock Host Dashboard
   shows other hosts' listings. A clean fix (seed a host id for the mock user + filter `getMySpaces`)
   risks emptying the demo dashboard and destabilizing the passing E2E, so it's held rather than rushed.

**Status update (implemented):** Items 1, 2, 3, 4, 6, and 7 have now been implemented —
payment-webhook atomic idempotency + `razorpay_order_id` unique-constraint migration + missing-amount
rejection (1, 2), the CSRF origin boundary and credential-aware Firebase init (3, 4), and
after-commit notification dispatch + the server-authoritative `hasReview` review gate (6, 7).
Item 5 (admin-cancellation actor) remains deferred — it waits on OQ-002 (admin role not yet built).
Item 8 (mock host identity) is cosmetic to the mock demo and is held to avoid destabilizing the E2E.
