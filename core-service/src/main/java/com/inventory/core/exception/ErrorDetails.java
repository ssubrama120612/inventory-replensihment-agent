package com.inventory.core.exception;

import java.util.LinkedHashMap;
import java.util.Map;

/** Small helper to build the optional "details" map of an error response. */
public final class ErrorDetails {

    private ErrorDetails() {
    }

    /** Usage: ErrorDetails.of("productId", 1, "availableQuantity", 50) */
    public static Map<String, Object> of(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            map.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return map;
    }
}
