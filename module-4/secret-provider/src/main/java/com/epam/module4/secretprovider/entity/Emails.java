package com.epam.module4.secretprovider.entity;

import java.util.Locale;

/**
 * Email addresses are compared ignoring case and surrounding whitespace, so that
 * {@code Alice@Example.com} logs in as {@code alice@example.com}.
 */
public final class Emails {

    private Emails() {
    }

    public static String normalize(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }
}
