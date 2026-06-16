package com.spacebook.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Space categories available on the platform.
 */
public enum SpaceCategory {
    DANCE_STUDIO("dance_studio"),
    MUSIC_REHEARSAL("music_rehearsal"),
    PHOTOGRAPHY_STUDIO("photography"),
    PODCAST_STUDIO("podcast"),
    EVENT_HALL("event_hall");

    private final String jsonValue;

    SpaceCategory(String jsonValue) {
        this.jsonValue = jsonValue;
    }

    @JsonValue
    public String getJsonValue() {
        return jsonValue;
    }

    @JsonCreator
    public static SpaceCategory fromValue(String value) {
        for (SpaceCategory cat : SpaceCategory.values()) {
            if (cat.jsonValue.equalsIgnoreCase(value)) {
                return cat;
            }
        }
        throw new IllegalArgumentException("Unknown space category: " + value);
    }
}
