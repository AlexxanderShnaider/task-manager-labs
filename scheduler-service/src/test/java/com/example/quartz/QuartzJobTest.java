package com.example.quartz;

import com.example.service.TaskScheduleService;
import org.junit.jupiter.api.Test;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuartzJobTest {

  @Test
  void reminderJobCallsServiceWithMergedParameters()
      throws Exception {

    TaskScheduleService service = mock(TaskScheduleService.class);
    JobExecutionContext context = mock(JobExecutionContext.class);

    JobDataMap data = new JobDataMap();
    data.put("limit", 10);
    data.put("source", "morning");

    when(context.getMergedJobDataMap()).thenReturn(data);

    new TaskReminderJob(service).execute(context);

    verify(service).recordPendingReminders(10, "morning");
  }

  @Test
  void missingParameterCausesExplicitFailure() {
    TaskScheduleService service = mock(TaskScheduleService.class);
    JobExecutionContext context = mock(JobExecutionContext.class);

    when(context.getMergedJobDataMap())
        .thenReturn(new JobDataMap());

    JobExecutionException exception = assertThrows(
        JobExecutionException.class,
        () -> new TaskReminderJob(service).execute(context));

    assertFalse(exception.refireImmediately());
    verifyNoInteractions(service);
  }

  @Test
  void serviceFailureDoesNotCauseImmediateRetry() {
    TaskScheduleService service = mock(TaskScheduleService.class);
    JobExecutionContext context = mock(JobExecutionContext.class);

    JobDataMap data = new JobDataMap();
    data.put("limit", 10);
    data.put("source", "morning");

    when(context.getMergedJobDataMap()).thenReturn(data);

    doThrow(new IllegalStateException("Database unavailable"))
        .when(service)
        .recordPendingReminders(10, "morning");

    JobExecutionException exception = assertThrows(
        JobExecutionException.class,
        () -> new TaskReminderJob(service).execute(context));

    assertFalse(exception.refireImmediately());
    verify(service, times(1))
        .recordPendingReminders(10, "morning");
  }

  @Test
  void summaryJobCallsService() throws Exception {
    TaskScheduleService service = mock(TaskScheduleService.class);
    JobExecutionContext context = mock(JobExecutionContext.class);

    JobDataMap data = new JobDataMap();
    data.put("source", "nightly");

    when(context.getMergedJobDataMap()).thenReturn(data);

    new TaskSummaryJob(service).execute(context);

    verify(service).recordDailySummary("nightly");
  }
}