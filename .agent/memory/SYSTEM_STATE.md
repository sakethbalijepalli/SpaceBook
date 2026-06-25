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

## In progress
*None* (Integration and core logic verified successfully)

## Environment
- Java: OpenJDK 25 (Homebrew)
- Node.js: v20.19.5
- Maven: 3.9.11
- Dev DB: H2 In-Memory DB (volatile, auto-seeds mock data on startup) or local PostgreSQL 15 at localhost:5432/spacebook_dev
- Redis: Local redis (runs with memory cache fallback if container is stopped)

