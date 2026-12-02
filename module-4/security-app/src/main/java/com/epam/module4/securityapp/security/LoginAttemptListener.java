package com.epam.module4.securityapp.security;

import com.epam.module4.securityapp.service.LoginAttemptService;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Passes the outcome of each login to {@link LoginAttemptService}. Only a wrong email or password
 * counts as a failure: a login rejected because the email is already blocked does not extend the
 * block.
 */
@Component
public class LoginAttemptListener {

    private final LoginAttemptService loginAttempts;

    public LoginAttemptListener(LoginAttemptService loginAttempts) {
        this.loginAttempts = loginAttempts;
    }

    @EventListener
    public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
        loginAttempts.recordFailure(event.getAuthentication().getName());
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        loginAttempts.recordSuccess(event.getAuthentication().getName());
    }
}
