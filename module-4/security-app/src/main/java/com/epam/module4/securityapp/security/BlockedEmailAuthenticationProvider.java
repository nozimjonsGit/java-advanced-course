package com.epam.module4.securityapp.security;

import com.epam.module4.securityapp.service.LoginAttemptService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;

/**
 * Rejects logins with a blocked email before the wrapped provider checks the password, so that
 * even the right password does not get in while the email is blocked. Emails that belong to no
 * user are blocked the same way, which does not reveal whether an account exists.
 */
public class BlockedEmailAuthenticationProvider implements AuthenticationProvider {

    private final AuthenticationProvider delegate;
    private final LoginAttemptService loginAttempts;

    public BlockedEmailAuthenticationProvider(AuthenticationProvider delegate, LoginAttemptService loginAttempts) {
        this.delegate = delegate;
        this.loginAttempts = loginAttempts;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        if (loginAttempts.isBlocked(authentication.getName())) {
            throw new LockedException("Email is blocked after too many failed logins");
        }
        return delegate.authenticate(authentication);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return delegate.supports(authentication);
    }
}
