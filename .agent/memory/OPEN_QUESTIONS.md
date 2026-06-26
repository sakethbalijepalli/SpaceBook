# Open Questions — SpaceBook India

## OQ-001: Photo Upload / Presigned URLs (MEDIUM-HIGH risk)

**Status:** Blocked — missing cloud storage credentials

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

**Status:** Not started — requires schema migration + admin role enforcement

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

**Status:** Partially scaffolded — mock flow works; real payments require Razorpay credentials

**What's needed:**
- `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET` environment variables
- Frontend Razorpay checkout SDK loaded from CDN (`https://checkout.razorpay.com/v1/checkout.js`)
- Webhook secret for HMAC verification already expected at `spacebook.razorpay.webhook-secret` in `application.properties`

**Current state:**
- `BookingService.createBooking` creates a Razorpay order (mock returns a fake `order_mock` ID)
- `WebhookService` handles `payment.captured` and `payment.failed` events with HMAC verification
- Frontend booking flow mocks the Razorpay window and immediately calls `/bookings/{id}/confirm`

**Risk note:** CRITICAL — payment processing. Requires human setup and production testing.
