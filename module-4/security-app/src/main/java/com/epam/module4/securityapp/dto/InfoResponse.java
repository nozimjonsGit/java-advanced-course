package com.epam.module4.securityapp.dto;

public record InfoResponse(
        String application,
        String javaVersion,
        int availableProcessors,
        long usedMemoryMegabytes,
        long uptimeSeconds) {
}
