package com.spacebook.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the combined image+video count cap on {@link SpaceDto} enforced by Bean Validation.
 */
class SpaceDtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static SpaceDto withPhotos(int count) {
        List<SpaceDto.SpacePhotoDto> photos = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            photos.add(SpaceDto.SpacePhotoDto.builder().url("https://cdn/" + i + ".jpg").sortOrder(i).build());
        }
        return SpaceDto.builder().photos(photos).build();
    }

    @Test
    void photos_atMax_isValid() {
        var violations = validator.validate(withPhotos(SpaceDto.MAX_PHOTOS));
        assertTrue(violations.isEmpty(), "15 items should be allowed");
    }

    @Test
    void photos_overMax_isRejected() {
        var violations = validator.validate(withPhotos(SpaceDto.MAX_PHOTOS + 1));
        assertEquals(1, violations.size());
        assertEquals("photos", violations.iterator().next().getPropertyPath().toString());
    }
}
