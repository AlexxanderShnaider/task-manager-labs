package com.example.service;

import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskScheduleService {

  private static final Logger log = LoggerFactory.getLogger(TaskScheduleService.class);

  private static final ZoneId ZONE = ZoneId.of("Europe/Kyiv");

  private final JdbcTemplate jdbcTemplate;

  @Transactional
  public int recordPendingReminders(int limit, String source) {
    validateSource(source);

    if (limit <= 0) {
      throw new IllegalArgumentException("Limit must be positive");
    }

    List<Long> taskIds = jdbcTemplate.queryForList(
        """
            SELECT id
            FROM tasks
            WHERE completed = FALSE
            ORDER BY id
            LIMIT ?
            """,
        Long.class,
        limit);

    LocalDate today = LocalDate.now(ZONE);
    int created = 0;

    for (Long taskId : taskIds) {
      created += jdbcTemplate.update(
          """
              INSERT INTO task_reminder_events
                  (task_id, reminder_date, source, created_at)
              VALUES (?, ?, ?, CURRENT_TIMESTAMP)
              ON CONFLICT (task_id, reminder_date) DO NOTHING
              """,
          taskId,
          Date.valueOf(today),
          source);
    }

    log.info(
        "Reminder job: source={}, checked={}, created={}",
        source, taskIds.size(), created);

    return created;
  }

  @Transactional
  public boolean recordDailySummary(String source) {
    validateSource(source);

    long total = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM tasks",
        Long.class);

    long completed = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM tasks WHERE completed = TRUE",
        Long.class);

    LocalDate today = LocalDate.now(ZONE);

    int inserted = jdbcTemplate.update(
        """
            INSERT INTO task_daily_summaries
                (summary_date, total_count, completed_count,
                 source, created_at)
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
            ON CONFLICT (summary_date) DO NOTHING
            """,
        Date.valueOf(today),
        total,
        completed,
        source);

    log.info(
        "Summary job: date={}, total={}, completed={}, created={}",
        today, total, completed, inserted == 1);

    return inserted == 1;
  }

  private void validateSource(String source) {
    if (source == null || source.isBlank() || source.length() > 40) {
      throw new IllegalArgumentException("Invalid job source");
    }
  }
}