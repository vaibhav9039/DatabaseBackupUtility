package com.dbbackup.util;

import java.util.regex.Pattern;

/**
 * Utility for masking sensitive information (passwords, keys) in log output and display strings.
 */
public final class PasswordMasker {

    private static final String MASK = "****";
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "(password|passwd|pwd|secret|key|token)([=:\"'\\s]+)([^\\s,;\"']+)",
            Pattern.CASE_INSENSITIVE
    );

    private PasswordMasker() {}

    /**
     * Masks any password-like values in the given string.
     *
     * @param input the string that may contain sensitive values
     * @return the string with sensitive values masked
     */
    public static String mask(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return PASSWORD_PATTERN.matcher(input).replaceAll("$1$2" + MASK);
    }

    /**
     * Masks a specific value completely (e.g., for display purposes).
     *
     * @param value the sensitive value
     * @return masked string showing only the first and last characters
     */
    public static String maskValue(String value) {
        if (value == null || value.isEmpty()) {
            return MASK;
        }
        if (value.length() <= 4) {
            return MASK;
        }
        return value.charAt(0) + "***" + value.charAt(value.length() - 1);
    }
}
