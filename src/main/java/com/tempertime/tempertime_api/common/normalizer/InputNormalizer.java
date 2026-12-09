package com.tempertime.tempertime_api.common.normalizer;

import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class InputNormalizer {

    /**
     * Normalizes a string by trimming leading and trailing spaces.
     */
    public String normalize(String input) {
        if (input == null) return null;
        return input.trim();
    }

    public String normalizeEmail(String input) {
        if (input == null) return null;
        return input.trim().toLowerCase(Locale.ROOT);
    }
}
