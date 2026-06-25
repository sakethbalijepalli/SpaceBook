# System state — last updated 2026-06-25

## Built and tested
- [x] Project scaffolding — workspace structure created
- [x] Git Repository — Initialized root git repo, linked to `https://github.com/sakethbalijepalli/SpaceBook.git`, and pushed Initial MVP & security audit commits
- [x] docker-compose.yml — PostgreSQL 15 + Redis 7
- [x] ADR-0001 through ADR-0002
- [x] Next.js 16 frontend pages & components (Space list, Space details, Guest reservation panels)
- [x] Geometric Balance design system style configurations (maximum 2px corners, mono spacing for costs/statuses)
- [x] Spring Boot backend (Flyway database schema migrations, JWT stateless token security, CORS)
- [x] Auth Service (MSG91 WhatsApp OTP login flow & fallback dev credentials)
- [x] Listing Service (filtered space search, details, and CRUD)
- [x] Booking Service (hourly availability check, pricing in paise, dynamic Razorpay checkout, cancellation, and SELECT FOR UPDATE pessimistic write lock)
- [x] Review Service (ratings integration, average recalculations)
- [x] Guest booking lifecycle UI (steps 1–7): browse → detail → book → Razorpay confirm → booking detail → cancel, with AuthGuard hydration-race fix
- [x] Host Dashboard (step 8): `GET /spaces/mine` endpoint, My Listings section (`useMySpaces`), create-listing wizard wired to `spacesApi.create` (Zod payload, rupees→paise ×100), host Decline action with inline confirm guard. Verified live in mock mode (Playwright host-flow E2E 18/18 green; backend 52/52)
- [x] Host edit listing: shared `ListingWizard` (create/edit modes), `useUpdateSpace`, `PUT /spaces/{id}` wired, `sessionSpaceOverrides` mock persistence. E2E 10/10 green (branch `claude/unimplemented-specs-audit-6egi3y`)
- [x] Host deactivate listing: `useDeactivateSpace`, inline Confirm/Cancel guard in `HostListings`. E2E verified.
- [x] Review submission (guest): `ReviewForm` (RHF + Zod, 5-star selector), `useCreateReview`, `POST /reviews`, integrated in booking detail page for confirmed/completed bookings.
- [x] User profile page: `UserService` + `UserController` (`GET/PUT /users/me`), `useProfile`/`useUpdateProfile` hooks, `/profile` page (RHF + Zod), Navbar user link. E2E 8/8 green. Backend 55/55 tests.

## Blocked (see OPEN_QUESTIONS.md)
- [ ] Photo upload / presigned URLs (OQ-001) — blocked on cloud storage credentials
- [ ] Admin approval + audit log (OQ-002) — HIGH risk, requires human sign-off on security design + DB migration
- [ ] Razorpay payment integration (OQ-003) — CRITICAL, requires credentials

## In progress
*None*

## Environment
- Java: OpenJDK 25 (Homebrew)
- Node.js: v20.19.5
- Maven: 3.9.11
- Dev DB: H2 In-Memory DB (volatile, auto-seeds mock data on startup) or local PostgreSQL 15 at localhost:5432/spacebook_dev
- Redis: Local redis (runs with memory cache fallback if container is stopped)

## Branch
All work since step 8: `claude/unimplemented-specs-audit-6egi3y`

