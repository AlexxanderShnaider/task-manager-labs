package com.example.quartz;

import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.Scheduler;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.impl.StdSchedulerFactory;

import static org.junit.jupiter.api.Assertions.*;

class QuartzNonConcurrentTest {

  @Test
  void executionsOfSameJobDoNotOverlap() throws Exception {
    BlockingJob.started = new CountDownLatch(1);
    BlockingJob.release = new CountDownLatch(1);
    BlockingJob.finished = new CountDownLatch(2);
    BlockingJob.active.set(0);
    BlockingJob.maxActive.set(0);

    Properties properties = new Properties();

    properties.setProperty(
        "org.quartz.scheduler.instanceName",
        "NonConcurrentTest-" + System.nanoTime());

    properties.setProperty(
        "org.quartz.threadPool.class",
        "org.quartz.simpl.SimpleThreadPool");

    properties.setProperty(
        "org.quartz.threadPool.threadCount", "2");

    properties.setProperty(
        "org.quartz.threadPool.threadPriority", "5");

    properties.setProperty(
        "org.quartz.jobStore.class",
        "org.quartz.simpl.RAMJobStore");

    Scheduler scheduler = new StdSchedulerFactory(properties).getScheduler();

    try {
      JobDetail job = JobBuilder.newJob(BlockingJob.class)
          .withIdentity("blocking-job", "test")
          .storeDurably()
          .build();

      scheduler.addJob(job, false);

      Trigger first = TriggerBuilder.newTrigger()
          .withIdentity("first-trigger", "test")
          .forJob(job)
          .startNow()
          .build();

      Trigger second = TriggerBuilder.newTrigger()
          .withIdentity("second-trigger", "test")
          .forJob(job)
          .startNow()
          .build();

      scheduler.scheduleJob(first);
      scheduler.scheduleJob(second);
      scheduler.start();

      assertTrue(BlockingJob.started.await(5, TimeUnit.SECONDS));

      assertEquals(1, BlockingJob.active.get());

      BlockingJob.release.countDown();

      assertTrue(BlockingJob.finished.await(5, TimeUnit.SECONDS));

      assertEquals(1, BlockingJob.maxActive.get());

    } finally {
      BlockingJob.release.countDown();
      scheduler.shutdown(true);
    }
  }

  @DisallowConcurrentExecution
  public static class BlockingJob implements Job {

    static CountDownLatch started;
    static CountDownLatch release;
    static CountDownLatch finished;

    static final AtomicInteger active = new AtomicInteger();
    static final AtomicInteger maxActive = new AtomicInteger();

    @Override
    public void execute(JobExecutionContext context)
        throws JobExecutionException {

      int running = active.incrementAndGet();

      maxActive.accumulateAndGet(running, Math::max);
      started.countDown();

      try {
        if (!release.await(5, TimeUnit.SECONDS)) {
          throw new JobExecutionException("Test timeout");
        }
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
        throw new JobExecutionException(exception);
      } finally {
        active.decrementAndGet();
        finished.countDown();
      }
    }
  }
}