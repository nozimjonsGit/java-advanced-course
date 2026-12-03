package com.epam.module4.securityapp.security;

import com.epam.module4.securityapp.service.LoginAttemptService;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;

/**
 * Guards the wrapped provider, which checks the password, against guessing.
 *
 * <ul>
 *     <li>Each login is counted before its password is checked, so that logins in parallel cannot
 *     get past the limit while the slow password hash is computed.</li>
 *     <li>A blocked email is rejected without checking the password, so even the right password
 *     does not get in.</li>
 *     <li>The failed login that blocks the email is reported as a block, not as a wrong password.</li>
 *     <li>Emails that belong to no user are blocked the same way, which does not reveal whether an
 *     account exists.</li>
 * </ul>
 */
public class BlockedEmailAuthenticationProvider implements AuthenticationProvider {

    private static final String BLOCKED = "Email is blocked after too many failed logins";

    private final AuthenticationProvider delegate;
    private final LoginAttemptService loginAttempts;

    public BlockedEmailAuthenticationProvider(AuthenticationProvider delegate, LoginAttemptService loginAttempts) {
        this.delegate = delegate;
        this.loginAttempts = loginAttempts;
    }

    /**
     * @return {@code null}, as the contract of {@link AuthenticationProvider} allows, when the
     *         wrapped provider cannot authenticate this kind of login
     */
    @Override
    public @Nullable Authentication authenticate(@NonNull Authentication authentication) {
        String email = authentication.getName();
        if (!loginAttempts.tryAttempt(email)) {
            throw new LockedException(BLOCKED);
        }
        try {
            Authentication result = delegate.authenticate(authentication);
            if (result != null) {
                loginAttempts.recordSuccess(email);
            }
            return result;
        } catch (BadCredentialsException e) {
            if (loginAttempts.isBlocked(email)) {
                throw new LockedException(BLOCKED, e);
            }
            throw e;
        }
    }

    @Override
    public boolean supports(@NonNull Class<?> authentication) {
        return delegate.supports(authentication);
    }
}
