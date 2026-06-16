package com.spacebook.dto;

import java.util.List;

public class PaginatedResponse<T> {
    private List<T> items;
    private String cursor;
    private boolean hasMore;

    public PaginatedResponse() {}

    public PaginatedResponse(List<T> items, String cursor, boolean hasMore) {
        this.items = items;
        this.cursor = cursor;
        this.hasMore = hasMore;
    }

    public List<T> getItems() { return items; }
    public void setItems(List<T> items) { this.items = items; }

    public String getCursor() { return cursor; }
    public void setCursor(String cursor) { this.cursor = cursor; }

    public boolean isHasMore() { return hasMore; }
    public void setHasMore(boolean hasMore) { this.hasMore = hasMore; }

    public static <T> PaginatedResponseBuilder<T> builder() {
        return new PaginatedResponseBuilder<>();
    }

    public static class PaginatedResponseBuilder<T> {
        private List<T> items;
        private String cursor;
        private boolean hasMore;

        public PaginatedResponseBuilder<T> items(List<T> items) { this.items = items; return this; }
        public PaginatedResponseBuilder<T> cursor(String cursor) { this.cursor = cursor; return this; }
        public PaginatedResponseBuilder<T> hasMore(boolean hasMore) { this.hasMore = hasMore; return this; }

        public PaginatedResponse<T> build() {
            return new PaginatedResponse<>(items, cursor, hasMore);
        }
    }
}
