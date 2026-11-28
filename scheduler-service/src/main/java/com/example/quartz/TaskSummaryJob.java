package com.example.quartz;

import com.example.service.TaskScheduleService;
import lombok.RequiredArgsConstructor;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@DisallowConcurrentExecution
@RequiredArgsConstructor
public class TaskSummaryJob implements Job {

  private static final Logger log = LoggerFactory.getLogger(TaskSummaryJob.class);

  private final TaskScheduleService scheduleService;

  @Override
  public void execute(JobExecutionContext context)
      throws JobExecutionException {

    try {
      String source = context.getMergedJobDataMap()
          .getString("source");

      if (source == null || source.isBlank()) {
        throw new IllegalArgumentException(
            "Missing job parameter: source");
      }

      scheduleService.recordDailySummary(source);

    } catch (RuntimeException exception) {
      log.error("TaskSummaryJob failed", exception);
      throw new JobExecutionException(exception, false);
    }
  }
}