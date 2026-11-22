package com.example.service;

import java.sql.Connection;

import javax.sql.DataSource;

import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class TaskScheduleIntegrationTest {

  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withDatabaseName("task_schedule_test")
      .withUsername("postgres")
      .withPassword("password");

  private static JdbcTemplate jdbcTemplate;
  private static TaskScheduleService service;

  @BeforeAll
  static void initializeDatabase() throws Exception {
    DataSource dataSource = new DriverManagerDataSource(
        postgres.getJdbcUrl(),
        postgres.getUsername(),
        postgres.getPassword());

    jdbcTemplate = new JdbcTemplate(dataSource);

    try (Connection connection = dataSource.getConnection();
        Liquibase liquibase = new Liquibase(
            "db/changelog/db.changelog-master.yaml",
            new ClassLoaderResourceAccessor(),
            new JdbcConnection(connection))) {

      liquibase.update(new Contexts(), new LabelExpression());
    }

    service = new TaskScheduleService(jdbcTemplate);
  }

  @BeforeEach
  void prepareTasks() {
    jdbcTemplate.execute(
        """
            TRUNCATE TABLE
                task_reminder_events,
                task_daily_summaries,
                tasks
            RESTART IDENTITY CASCADE
            """);

    jdbcTemplate.update(
        "INSERT INTO tasks (title, description, completed) " +
            "VALUES (?, ?, ?)",
        "Task 1", "Pending task", false);

    jdbcTemplate.update(
        "INSERT INTO tasks (title, description, completed) " +
            "VALUES (?, ?, ?)",
        "Task 2", "Pending task", false);

    jdbcTemplate.update(
        "INSERT INTO tasks (title, description, completed) " +
            "VALUES (?, ?, ?)",
        "Task 3", "Completed task", true);
  }

  @Test
  void remindersAreIdempotent() {
    int firstRun = service.recordPendingReminders(10, "morning");
    int secondRun = service.recordPendingReminders(10, "evening");

    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM task_reminder_events",
        Long.class);

    assertEquals(2, firstRun);
    assertEquals(0, secondRun);
    assertEquals(2L, count);
  }

  @Test
  void dailySummaryIsIdempotent() {
    boolean firstRun = service.recordDailySummary("nightly");
    boolean secondRun = service.recordDailySummary("manual");

    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM task_daily_summaries",
        Long.class);

    Long total = jdbcTemplate.queryForObject(
        "SELECT total_count FROM task_daily_summaries",
        Long.class);

    Long completed = jdbcTemplate.queryForObject(
        "SELECT completed_count FROM task_daily_summaries",
        Long.class);

    assertTrue(firstRun);
    assertFalse(secondRun);

    assertEquals(1L, count);
    assertEquals(3L, total);
    assertEquals(1L, completed);
  }

  @Test
  void liquibaseCreatesQuartzTables() {
    Integer count = jdbcTemplate.queryForObject(
        """
            SELECT COUNT(*)
            FROM information_schema.tables
            WHERE table_schema = 'public'
              AND table_name LIKE 'qrtz%'
            """,
        Integer.class);

    assertEquals(11, count);
  }
}