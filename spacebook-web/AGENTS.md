# SpaceBook India — Agent Rules

## Operational Loop (every session)
1. Read this file first.
2. Execute the task.
3. Update "Session State" section before closing.

---

## Stack (do not deviate)

**Frontend** — `spacebook-web/`
- Next.js 16 · React 19 · TypeScript strict
- Tailwind v4 · Zustand · TanStack Query v5
- React Hook Form + Zod · lucide-react

**Backend** — `spacebook-backend/`
- Spring Boot 3.4 · Java · Spring Security · JJWT
- Spring Data JPA · Flyway · PostgreSQL (prod) · H2 (dev)
- Spring Data Redis · Bean Validation

---

## Source Layout

```
spacebook-web/src/
  app/           # Next.js App Router pages
  components/    # ui/, layout/, spaces/ — feature-organised
  lib/           # api.ts, auth.ts, utils.ts, mock-data.ts, query-*.ts
  hooks/         # useSpaces.ts, useBookings.ts
  types/         # index.ts
.agent/memory/   # SYSTEM_STATE.md · PATTERNS.md · OPEN_QUESTIONS.md
```

---

## Non-Negotiable Rules

### Security
- Parameterised queries only — no SQL string concatenation ever
- Auth + role check at the top of every API route before any logic
- Never expose raw DB errors or stack traces to client — catch server-side, return clean `ApiResponse`
- No secrets in code — env vars only; keep `.env.example` updated
- Only `NEXT_PUBLIC_*` vars go to the browser
- No `dangerouslySetInnerHTML`
- Razorpay webhooks: verify `X-Razorpay-Signature` HMAC before processing

### Type Safety
- TypeScript strict mode — no `any`, no untyped `as` outside API boundary
- Zod for all API response + form validation
- React Hook Form + Zod resolver for every form
- Java: records for DTOs, sealed classes for result types, Bean Validation on all inbound payloads, `@Transactional` at service layer only, MapStruct for entity↔DTO mapping, max method length 30 lines

### Money
- Backend: `Integer` (paise) only — never float/double/BigDecimal
- Frontend: `formatINR(paise)` from `lib/utils.ts` only — never divide by 100 inline
- Display: always `font-mono`

### API Response Pattern
- All controllers return `ResponseEntity<ApiResponse<T>>` — never a naked DTO, never throw from a controller
- Frontend must handle the `success: false` envelope and show a user-friendly message

### Error Handling
- Every `async/await` in a `try/catch`
- Never let errors bubble to the client as raw messages

### Booking Overlap (critical)
- Always use PostgreSQL EXCLUDE constraint + `SELECT FOR UPDATE` in the same transaction
- Never check slot availability in application code alone
- See: `booking-service/.../BookingRepository.java#checkAndLock()`

### Async
- Notifications, emails, PDFs → `@Async` or background queue — never in request thread

### Dependencies
- Verify package name on npmjs.com or mvnrepository.com before adding
- State the name + reason when introducing a new dep

### Design System (Geometric Balance)
- Max border-radius: `rounded-sm` (2px) — never `rounded-lg` or higher
- Prices + statuses: `font-mono` (Fira Code)
- Headings + CTAs: `font-display` (Space Grotesk)
- Body: `font-sans` (Inter)
- Eyebrow labels: `text-[10px] font-bold uppercase tracking-widest`
- No gradients (`bg-gradient-*` banned), no heavy shadows (`shadow-sm` hover only)
- All interactive elements: `focus:outline-none focus:ring-2 focus:ring-violet-500`

### Code Style
- Functional components + hooks only — no class components
- Max component length: 200 lines; extract beyond that
- No `console.log` in production code
- Conventional commits; no direct pushes to `main`

---

## Risk Classification

| Level | Examples | Proceed? |
|---|---|---|
| LOW | Utils, UI components, tests, docs | Yes — log in SYSTEM_STATE |
| MEDIUM | New endpoint, DB migration, new dep | No — note in PR, wait for ✅ |
| HIGH | Auth, payment webhook, CORS, RLS | No — add to OPEN_QUESTIONS, stop |
| CRITICAL | Prod DB, secret rotation, CI gates | Never — human only |

---

## Self-Diagnosis (on failure)
1. Read full error — never guess
2. Apply minimal fix, re-run
3. After 3 failed attempts: stop, write to `.agent/memory/KNOWN_ISSUES.md`
4. Never use `// @ts-ignore`, `@SuppressWarnings`, or disable lint rules

---

## After Every Session
- Update `.agent/memory/SYSTEM_STATE.md`
- Append entry to `.agent/memory/AGENT_LOG.md` (task · risk level · files changed · outcome)
- MEDIUM+ blockers → `.agent/memory/OPEN_QUESTIONS.md`

---

## Environment
| Tool | Version |
|---|---|
| Java | OpenJDK 25 (Homebrew) |
| Node.js | v20.19.5 |
| Maven | 3.9.11 |
| Dev DB | H2 in-memory (auto-seeds) or PostgreSQL 15 @ localhost:5432/spacebook_dev |
| Redis | Local (memory cache fallback if container stopped) |
| Frontend | localhost:3000 |

## Session State
<!-- Agent updates this section each session -->
**Last updated:** 2026-06-15
**Build state:** See `.agent/memory/SYSTEM_STATE.md`
**Blockers:** None
**Next task:** —