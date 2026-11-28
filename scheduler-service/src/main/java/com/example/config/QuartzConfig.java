package com.example.config;

import com.example.quartz.TaskReminderJob;
import com.example.quartz.TaskSummaryJob;
import java.util.TimeZone;

import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuartzConfig {

  public static final String GROUP = "task-maintenance";
  public static final String REMINDER_JOB = "pending-reminders";
  public static final String SUMMARY_JOB = "daily-summary";

  private static final String TIME_ZONE = "Europe/Kyiv";

  @Bean
  public JobDetail reminderJobDetail() {
    return JobBuilder.newJob(TaskReminderJob.class)
        .withIdentity(REMINDER_JOB, GROUP)
        .usingJobData("limit", 20)
        .usingJobData("source", "scheduled")
        .storeDurably()
        .build();
  }

  @Bean
  public JobDetail summaryJobDetail() {
    return JobBuilder.newJob(TaskSummaryJob.class)
        .withIdentity(SUMMARY_JOB, GROUP)
        .usingJobData("source", "scheduled")
        .storeDurably()
        .build();
  }

  @Bean
  public Trigger morningReminderTrigger(
      @Qualifier("reminderJobDetail") JobDetail jobDetail) {

    return TriggerBuilder.newTrigger()
        .withIdentity("morning-reminders", GROUP)
        .forJob(jobDetail)
        .usingJobData("limit", 10)
        .usingJobData("source", "morning")
        .withSchedule(
            CronScheduleBuilder
                .cronSchedule("0 0 9 * * ?")
                .inTimeZone(TimeZone.getTimeZone(TIME_ZONE))
                .withMisfireHandlingInstructionDoNothing())
        .build();
  }

  @Bean
  public Trigger eveningReminderTrigger(
      @Qualifier("reminderJobDetail") JobDetail jobDetail) {

    return TriggerBuilder.newTrigger()
        .withIdentity("evening-reminders", GROUP)
        .forJob(jobDetail)
        .usingJobData("limit", 30)
        .usingJobData("source", "evening")
        .withSchedule(
            CronScheduleBuilder
                .cronSchedule("0 0 18 * * ?")
                .inTimeZone(TimeZone.getTimeZone(TIME_ZONE))
                .withMisfireHandlingInstructionDoNothing())
        .build();
  }

  @Bean
  public Trigger summaryTrigger(
      @Qualifier("summaryJobDetail") JobDetail jobDetail) {

    return TriggerBuilder.newTrigger()
        .withIdentity("nightly-summary", GROUP)
        .forJob(jobDetail)
        .usingJobData("source", "nightly")
        .withSchedule(
            CronScheduleBuilder
                .cronSchedule("0 0 23 * * ?")
                .inTimeZone(TimeZone.getTimeZone(TIME_ZONE))
                .withMisfireHandlingInstructionDoNothing())
        .build();
  }
}