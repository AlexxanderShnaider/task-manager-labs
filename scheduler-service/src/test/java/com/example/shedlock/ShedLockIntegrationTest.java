package com.example.shedlock;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.SimpleLock;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class ShedLockIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> database =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void twoInstancesCannotExecuteTheSameLockedTaskSimultaneously() {

        var dataSource = new DriverManagerDataSource(
                database.getJdbcUrl(),
                database.getUsername(),
                database.getPassword());

        var jdbc = new JdbcTemplate(dataSource);

        jdbc.execute("""
                CREATE TABLE shedlock (
                    name VARCHAR(64) PRIMARY KEY,
                    lock_until TIMESTAMP NOT NULL,
                    locked_at TIMESTAMP NOT NULL,
                    locked_by VARCHAR(255) NOT NULL
                )
                """);

        var first = new JdbcTemplateLockProvider(
                JdbcTemplateLockProvider.Configuration.builder()
                        .withJdbcTemplate(jdbc)
                        .usingDbTime()
                        .build());

        var second = new JdbcTemplateLockProvider(
                JdbcTemplateLockProvider.Configuration.builder()
                        .withJdbcTemplate(new JdbcTemplate(dataSource))
                        .usingDbTime()
                        .build());

        var lockConfig = new LockConfiguration(
                Instant.now(),
                "lab10-test-lock",
                Duration.ofSeconds(30),
                Duration.ZERO);

        Optional<SimpleLock> firstLock = first.lock(lockConfig);

        assertTrue(firstLock.isPresent());

        try {
            assertTrue(
                    second.lock(lockConfig).isEmpty(),
                    "Second instance must skip the locked task");
        } finally {
            firstLock.orElseThrow().unlock();
        }

        Optional<SimpleLock> secondLock = second.lock(
                new LockConfiguration(
                        Instant.now(),
                        "lab10-test-lock",
                        Duration.ofSeconds(30),
                        Duration.ZERO));

        assertTrue(
                secondLock.isPresent(),
                "After unlock another instance can acquire the lock");

        secondLock.orElseThrow().unlock();
    }
}
