package com.example.config;

import com.example.quartz.TaskReminderJob;
import com.example.quartz.TaskSummaryJob;
import org.junit.jupiter.api.Test;
import org.quartz.CronTrigger;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.Trigger;

import static org.junit.jupiter.api.Assertions.*;

class QuartzConfigTest {

  private final QuartzConfig config = new QuartzConfig();

  @Test
  void jobsHaveCorrectIdentityAndClasses() {
    JobDetail reminders = config.reminderJobDetail();
    JobDetail summary = config.summaryJobDetail();

    assertEquals("pending-reminders", reminders.getKey().getName());
    assertEquals(QuartzConfig.GROUP, reminders.getKey().getGroup());
    assertEquals(TaskReminderJob.class, reminders.getJobClass());

    assertEquals("daily-summary", summary.getKey().getName());
    assertEquals(QuartzConfig.GROUP, summary.getKey().getGroup());
    assertEquals(TaskSummaryJob.class, summary.getJobClass());

    assertTrue(reminders.isDurable());
    assertTrue(summary.isDurable());
  }

  @Test
  void reminderJobHasTwoTriggers() {
    JobDetail job = config.reminderJobDetail();

    Trigger morning = config.morningReminderTrigger(job);
    Trigger evening = config.eveningReminderTrigger(job);

    assertEquals(job.getKey(), morning.getJobKey());
    assertEquals(job.getKey(), evening.getJobKey());

    assertEquals("morning-reminders", morning.getKey().getName());
    assertEquals("evening-reminders", evening.getKey().getName());
    assertEquals(QuartzConfig.GROUP, morning.getKey().getGroup());
    assertEquals(QuartzConfig.GROUP, evening.getKey().getGroup());
  }

  @Test
  void triggerParametersOverrideJobDefaults() {
    JobDetail job = config.reminderJobDetail();
    Trigger morning = config.morningReminderTrigger(job);

    JobDataMap merged = new JobDataMap(job.getJobDataMap());
    merged.putAll(morning.getJobDataMap());

    assertEquals(20, job.getJobDataMap().getInt("limit"));
    assertEquals(10, merged.getInt("limit"));
    assertEquals("morning", merged.getString("source"));
  }

  @Test
  void cronTriggersHaveExplicitTimeZoneAndMisfirePolicy() {
    JobDetail reminders = config.reminderJobDetail();
    JobDetail summary = config.summaryJobDetail();

    CronTrigger morning = (CronTrigger) config.morningReminderTrigger(reminders);

    CronTrigger evening = (CronTrigger) config.eveningReminderTrigger(reminders);

    CronTrigger nightly = (CronTrigger) config.summaryTrigger(summary);

    for (CronTrigger trigger : new CronTrigger[] { morning, evening, nightly }) {

      assertEquals("Europe/Kyiv", trigger.getTimeZone().getID());

      assertEquals(
          CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING,
          trigger.getMisfireInstruction());
    }

    assertEquals("0 0 9 * * ?", morning.getCronExpression());
    assertEquals("0 0 18 * * ?", evening.getCronExpression());
    assertEquals("0 0 23 * * ?", nightly.getCronExpression());
  }

  @Test
  void jobDisallowsConcurrentExecution() {
    assertTrue(config.reminderJobDetail()
        .isConcurrentExectionDisallowed());

    assertTrue(config.summaryJobDetail()
        .isConcurrentExectionDisallowed());
  }
}