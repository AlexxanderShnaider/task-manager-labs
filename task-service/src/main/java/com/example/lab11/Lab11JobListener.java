package com.example.lab11;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;

@RequiredArgsConstructor
public class Lab11JobListener implements JobExecutionListener {
    private static final Logger log = LoggerFactory.getLogger(Lab11JobListener.class);
    private final TaskCsvImportRunRepository repository;

    @Override
    public void beforeJob(JobExecution execution) {
        String filename = execution.getJobParameters().getString("filename");
        Lab11AuditIdentity.setImportIdentity("batch-import:" + filename);
    }

    @Override
    public void afterJob(JobExecution execution) {
        try {
            Long id = execution.getJobParameters().getLong("runId");
            repository.findById(id).ifPresent(run -> {
                run.setStatus(execution.getStatus().name());
                run.setLastDiagnostic(execution.getExitStatus().getExitDescription()
                        .substring(0, Math.min(500, execution.getExitStatus().getExitDescription().length())));
                repository.save(run);
            });
            log.info("LAB11 CSV JOB executionId={} status={}", execution.getId(), execution.getStatus());
        } finally {
            Lab11AuditIdentity.clear();
        }
    }
}
