-- V1 — Initial schema for SpaceBook India MVP
-- All monetary amounts are stored as integer paise (1 INR = 100 paise).

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    phone         VARCHAR(15)  NOT NULL UNIQUE,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(100),
    role          VARCHAR(10)  NOT NULL,
    avatar_url    VARCHAR(512),
    is_verified   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE spaces (
    id              UUID PRIMARY KEY,
    host_id         UUID         NOT NULL REFERENCES users(id),
    title           VARCHAR(200) NOT NULL,
    description     TEXT         NOT NULL,
    category        VARCHAR(30)  NOT NULL,
    city            VARCHAR(20)  NOT NULL,
    address         VARCHAR(500) NOT NULL,
    latitude        DOUBLE PRECISION,
    longitude       DOUBLE PRECISION,
    price_per_hour  INTEGER      NOT NULL,
    min_hours       INTEGER      NOT NULL DEFAULT 1,
    max_capacity    INTEGER      NOT NULL,
    cover_photo_url VARCHAR(512),
    rules           TEXT,
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    average_rating  DOUBLE PRECISION,
    review_count    INTEGER      NOT NULL DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_spaces_city     ON spaces(city);
CREATE INDEX idx_spaces_category ON spaces(category);
CREATE INDEX idx_spaces_host_id  ON spaces(host_id);
CREATE INDEX idx_spaces_active   ON spaces(is_active);

-- Supplementary tables for Space collections
CREATE TABLE space_photos (
    space_id  UUID         NOT NULL REFERENCES spaces(id) ON DELETE CASCADE,
    photo_url VARCHAR(512) NOT NULL
);

CREATE TABLE space_amenities (
    space_id UUID        NOT NULL REFERENCES spaces(id) ON DELETE CASCADE,
    amenity  VARCHAR(100) NOT NULL
);

CREATE TABLE availability_windows (
    id          UUID PRIMARY KEY,
    space_id    UUID        NOT NULL REFERENCES spaces(id) ON DELETE CASCADE,
    day_of_week VARCHAR(10) NOT NULL,
    open_time   TIME        NOT NULL,
    close_time  TIME        NOT NULL
);

CREATE INDEX idx_avail_space_id ON availability_windows(space_id);

CREATE TABLE bookings (
    id                  UUID PRIMARY KEY,
    guest_id            UUID        NOT NULL REFERENCES users(id),
    space_id            UUID        NOT NULL REFERENCES spaces(id),
    booking_date        DATE        NOT NULL,
    start_time          TIME        NOT NULL,
    end_time            TIME        NOT NULL,
    duration_hours      INTEGER     NOT NULL,
    total_amount        INTEGER     NOT NULL,
    platform_fee        INTEGER     NOT NULL,
    host_payout         INTEGER     NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    razorpay_order_id   VARCHAR(100),
    razorpay_payment_id VARCHAR(100),
    cancellation_reason VARCHAR(500),
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_bookings_guest_id ON bookings(guest_id);
CREATE INDEX idx_bookings_space_id ON bookings(space_id);
CREATE INDEX idx_bookings_status   ON bookings(status);
CREATE INDEX idx_bookings_date     ON bookings(booking_date);

CREATE TABLE reviews (
    id         UUID PRIMARY KEY,
    booking_id UUID    NOT NULL UNIQUE REFERENCES bookings(id),
    space_id   UUID    NOT NULL REFERENCES spaces(id),
    guest_id   UUID    NOT NULL REFERENCES users(id),
    rating     INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reviews_space_id ON reviews(space_id);
CREATE INDEX idx_reviews_guest_id ON reviews(guest_id);
