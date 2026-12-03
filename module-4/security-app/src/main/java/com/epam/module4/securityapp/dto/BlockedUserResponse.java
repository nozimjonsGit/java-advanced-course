package com.epam.module4.securityapp.dto;

import java.time.Instant;

public record BlockedUserResponse(String email, Instant blockedUntil) {
}
