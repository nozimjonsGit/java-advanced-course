package com.epam.module4.secretprovider;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SecretProviderApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecretProviderApplication.class, args);
    }
}
