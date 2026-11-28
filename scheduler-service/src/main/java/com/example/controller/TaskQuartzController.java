package com.example.controller;

import com.example.config.QuartzConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import lombok.RequiredArgsConstructor;
import org.quartz.CronTrigger;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.impl.matchers.GroupMatcher;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks/quartz")
@RequiredArgsConstructor
public class TaskQuartzController {

  private final Scheduler scheduler;
  private final JdbcTemplate jdbcTemplate;

  @PostMapping("/run/reminders")
  public ResponseEntity<Map<String, String>> runReminders(
      @RequestParam(defaultValue = "10") int limit)
      throws SchedulerException {

    if (limit <= 0) {
      return ResponseEntity.badRequest().body(
          Map.of("error", "Limit must be positive"));
    }

    JobDataMap data = new JobDataMap();
    data.put("limit", limit);
    data.put("source", "manual");

    scheduler.triggerJob(
        JobKey.jobKey(
            QuartzConfig.REMINDER_JOB,
            QuartzConfig.GROUP),
        data);

    return ResponseEntity.accepted().body(
        Map.of("message", "Reminder job scheduled"));
  }

  @PostMapping("/run/summary")
  public ResponseEntity<Map<String, String>> runSummary()
      throws SchedulerException {

    JobDataMap data = new JobDataMap();
    data.put("source", "manual");

    scheduler.triggerJob(
        JobKey.jobKey(
            QuartzConfig.SUMMARY_JOB,
            QuartzConfig.GROUP),
        data);

    return ResponseEntity.accepted().body(
        Map.of("message", "Summary job scheduled"));
  }

  @GetMapping("/status")
  public Map<String, Object> status() throws SchedulerException {

    List<Map<String, Object>> jobs = new ArrayList<>();

    for (JobKey jobKey : scheduler.getJobKeys(
        GroupMatcher.jobGroupEquals(QuartzConfig.GROUP))) {

      JobDetail job = scheduler.getJobDetail(jobKey);

      List<Map<String, Object>> triggers = new ArrayList<>();

      for (Trigger trigger : scheduler.getTriggersOfJob(jobKey)) {

        String timeZone = trigger instanceof CronTrigger cron
            ? cron.getTimeZone().getID()
            : "N/A";

        String nextFireTime = trigger.getNextFireTime() == null
            ? "none"
            : trigger.getNextFireTime().toInstant().toString();

        triggers.add(Map.of(
            "name", trigger.getKey().getName(),
            "group", trigger.getKey().getGroup(),
            "nextFireTime", nextFireTime,
            "timeZone", timeZone,
            "misfireInstruction", trigger.getMisfireInstruction()));
      }

      jobs.add(Map.of(
          "name", job.getKey().getName(),
          "group", job.getKey().getGroup(),
          "triggers", triggers));
    }

    Long reminders = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM task_reminder_events",
        Long.class);

    Long summaries = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM task_daily_summaries",
        Long.class);

    return Map.of(
        "jobs", jobs,
        "reminderRecords", reminders,
        "summaryRecords", summaries);
  }
}