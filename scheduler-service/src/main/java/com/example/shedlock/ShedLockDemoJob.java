package com.example.shedlock;

import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "app.lab10.shedlock",
        name = "enabled",
        havingValue = "true")
public class ShedLockDemoJob {

    private static final Logger log =
            LoggerFactory.getLogger(ShedLockDemoJob.class);

    @Value("${app.instance-id:local}")
    private String instanceId;

    @Scheduled(cron = "${app.lab10.shedlock.cron:*/15 * * * * *}")
    @SchedulerLock(
            name = "lab10ScheduledDemo",
            lockAtMostFor = "${app.lab10.shedlock.lock-at-most-for:PT30S}",
            lockAtLeastFor = "${app.lab10.shedlock.lock-at-least-for:PT12S}")
    public void execute() {
        LockAssert.assertLocked();

        log.info("LAB10 SHEDLOCK START instance={}", instanceId);

        try {
            Thread.sleep(4000);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn(
                    "LAB10 SHEDLOCK INTERRUPTED instance={}",
                    instanceId);
        } finally {
            log.info("LAB10 SHEDLOCK END instance={}", instanceId);
        }
    }
}
