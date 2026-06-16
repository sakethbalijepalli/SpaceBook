package com.spacebook.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * MVP cities (Phase 1).
 */
public enum City {
    HYDERABAD("hyderabad"),
    BANGALORE("bangalore"),
    MUMBAI("mumbai"),
    DELHI_NCR("delhi_ncr");

    private final String jsonValue;

    City(String jsonValue) {
        this.jsonValue = jsonValue;
    }

    @JsonValue
    public String getJsonValue() {
        return jsonValue;
    }

    @JsonCreator
    public static City fromValue(String value) {
        for (City city : City.values()) {
            if (city.jsonValue.equalsIgnoreCase(value)) {
                return city;
            }
        }
        throw new IllegalArgumentException("Unknown city: " + value);
    }
}
