package com.epam.module4.securityapp.entity;

import java.util.Locale;

/**
 * Email addresses are compared ignoring case and surrounding whitespace, so that
 * {@code Admin@Example.com} logs in, and is blocked, as {@code admin@example.com}.
 */
public final class Emails {

    /** The longest email address that SMTP allows, and the length of the email column. */
    public static final int MAX_LENGTH = 254;

    private Emails() {
    }

    public static String normalize(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }
}
