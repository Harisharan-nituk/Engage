package com.engage.customer.service;

import com.engage.common.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdentityNormalizerTest {

    @Test
    void emailIsTrimmedAndLowercased() {
        assertEquals("ada@shop.test", IdentityNormalizer.email("  Ada@Shop.TEST "));
        assertNull(IdentityNormalizer.email("  "));
    }

    @Test
    void phoneKeepsLeadingPlusAndDigits() {
        assertEquals("+919876543210", IdentityNormalizer.phone("+91 98765-43210"));
        assertEquals("9876543210", IdentityNormalizer.phone("98765 43210"));
    }

    @Test
    void phoneRejectsTooShortValues() {
        assertThrows(ApiException.class, () -> IdentityNormalizer.phone("123"));
    }
}
