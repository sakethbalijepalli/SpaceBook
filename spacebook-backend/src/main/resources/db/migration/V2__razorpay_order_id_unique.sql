-- Enforce one booking per Razorpay order so webhook processing is idempotent.
-- NULLs remain distinct (a booking may exist before an order is created), so this
-- only blocks duplicate non-null order IDs. No existing rows to conflict with.
ALTER TABLE bookings
    ADD CONSTRAINT uq_bookings_razorpay_order_id UNIQUE (razorpay_order_id);
