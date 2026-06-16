# Established code patterns

## API response envelope
All controllers return ResponseEntity<ApiResponse<T>>.
Never return a naked DTO or throw an exception from a controller.
See: gateway/src/.../ApiResponse.java

## Money formatting
Backend: always Integer (paise). Never BigDecimal, never Double.
Frontend: always formatINR(paise) from lib/utils.ts. Never divide by 100 inline.

## Booking overlap check
Always use the PostgreSQL EXCLUDE constraint + a SELECT FOR UPDATE in the
same transaction. Never check availability in application code alone.
See: booking-service/.../BookingRepository.java#checkAndLock()

## Design system — Geometric Balance
- Max border-radius: rounded-sm (2px). Never rounded-lg, rounded-full.
- Monetary values and statuses: font-mono (Fira Code).
- Headings and CTAs: font-display (Space Grotesk).
- Body text: font-sans (Inter).
- No gradients, no heavy shadows (shadow-sm on hover only).
- Eyebrow labels: text-[10px] font-bold uppercase tracking-widest.

## TypeScript
- strict mode, no `any`, no `as` except at API boundary.
- Zod for runtime validation of API responses and form inputs.
- React Hook Form + Zod resolver for all forms.

## Java
- Records for DTOs, sealed classes for result types.
- Bean Validation on all inbound DTOs.
- @Transactional only at service layer.
- MapStruct for entity ↔ DTO mapping.
- Max method length: 30 lines.
