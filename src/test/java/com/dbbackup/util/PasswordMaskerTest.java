package com.dbbackup.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordMaskerTest {

    @Test
    void masksSensitiveKeysInText() {
        String raw = "Connecting with user=admin password=mySecret123 token:abcXYZ";
        String masked = PasswordMasker.mask(raw);

        assertFalse(masked.contains("mySecret123"));
        assertFalse(masked.contains("abcXYZ"));
        assertTrue(masked.contains("password=****"));
        assertTrue(masked.contains("token:****"));
        assertTrue(masked.contains("user=admin"));
    }

    @Test
    void maskValueHandlesShortAndLongValues() {
        assertEquals("****", PasswordMasker.maskValue(null));
        assertEquals("****", PasswordMasker.maskValue(""));
        assertEquals("****", PasswordMasker.maskValue("1234"));
        assertEquals("m***3", PasswordMasker.maskValue("mysecret123"));
    }
}
