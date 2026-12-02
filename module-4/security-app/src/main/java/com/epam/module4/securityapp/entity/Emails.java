package com.epam.module4.securityapp.entity;

import java.util.Locale;

/**
 * Email addresses are compared ignoring case and surrounding whitespace, so that
 * {@code Admin@Example.com} logs in, and is blocked, as {@code admin@example.com}.
 */
public final class Emails {

    private Emails() {
    }

    public static String normalize(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }
}
