package com.example.quartz;

import com.example.service.TaskScheduleService;
import lombok.RequiredArgsConstructor;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@DisallowConcurrentExecution
@RequiredArgsConstructor
public class TaskReminderJob implements Job {

  private static final Logger log = LoggerFactory.getLogger(TaskReminderJob.class);

  private final TaskScheduleService scheduleService;

  @Override
  public void execute(JobExecutionContext context)
      throws JobExecutionException {

    try {
      JobDataMap data = context.getMergedJobDataMap();

      Object rawLimit = data.get("limit");
      if (!(rawLimit instanceof Integer limit) || limit <= 0) {
        throw new IllegalArgumentException(
            "Missing or invalid job parameter: limit");
      }

      String source = data.getString("source");
      if (source == null || source.isBlank()) {
        throw new IllegalArgumentException(
            "Missing job parameter: source");
      }

      scheduleService.recordPendingReminders(limit, source);

    } catch (RuntimeException exception) {
      log.error("TaskReminderJob failed", exception);
      throw new JobExecutionException(exception, false);
    }
  }
}