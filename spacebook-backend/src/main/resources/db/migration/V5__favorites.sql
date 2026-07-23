-- V5 — Favorites (wishlist)
-- A guest can save spaces to a personal wishlist. One row per (user, space) pair.

CREATE TABLE favorites (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL REFERENCES users(id),
    space_id   UUID NOT NULL REFERENCES spaces(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_favorites_user_space UNIQUE (user_id, space_id)
);

CREATE INDEX idx_favorites_user_id ON favorites(user_id);
CREATE INDEX idx_favorites_space_id ON favorites(space_id);
