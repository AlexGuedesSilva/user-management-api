package com.alexguedes.usermanagement.infrastructure.persistence.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.alexguedes.usermanagement.infrastructure.persistence.repository")
public class DataConfig {
}
