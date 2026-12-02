package com.example.lab11;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "lab11AuditorAware")
public class Lab11AuditConfiguration {
    @Bean("lab11AuditorAware")
    public AuditorAware<String> auditorAware() {
        return () -> java.util.Optional.of(Lab11AuditIdentity.current());
    }
}
