package com.epam.module4.secretprovider.config;

import com.epam.module4.secretprovider.service.SecretService;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/**
 * Deletes the secrets that were never opened in time, every {@link SecretProperties#cleanupInterval()}.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class SchedulingConfig implements SchedulingConfigurer {

    private final SecretService secretService;
    private final SecretProperties properties;

    public SchedulingConfig(SecretService secretService, SecretProperties properties) {
        this.secretService = secretService;
        this.properties = properties;
    }

    @Override
    public void configureTasks(@NonNull ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(secretService::deleteExpired, properties.cleanupInterval());
    }
}
