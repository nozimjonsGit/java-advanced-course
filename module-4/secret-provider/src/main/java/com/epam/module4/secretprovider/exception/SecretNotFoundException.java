package com.epam.module4.secretprovider.exception;

/**
 * The link belongs to no secret: it was already opened, or it never existed.
 */
public class SecretNotFoundException extends RuntimeException {

    public SecretNotFoundException() {
        super("No secret for this link: it was already opened, or it never existed");
    }
}
