package com.tempertime.tempertime_api.common.normalizer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class InputNormalizerTest {

    private final InputNormalizer inputNormalizer = new InputNormalizer();

    @Test
    void shouldTrimAndLowercaseEmail_whenEmailHasSpacesAndUppercase() {

        String result = inputNormalizer.normalizeEmail("  John@X.com ");

        assertThat(result).isEqualTo("john@x.com");
    }

    @Test
    void shouldReturnSameEmail_whenEmailIsAlreadyNormalized() {

        String result = inputNormalizer.normalizeEmail("john@x.com");

        assertThat(result).isEqualTo("john@x.com");
    }

    @Test
    void shouldReturnNull_whenEmailIsNull() {

        String result = inputNormalizer.normalizeEmail(null);

        assertThat(result).isNull();
    }

    @Test
    void shouldTrimWithoutChangingCase_whenNormalizingGenericInput() {

        String result = inputNormalizer.normalize("  John Doe ");

        assertThat(result).isEqualTo("John Doe");
    }
}
