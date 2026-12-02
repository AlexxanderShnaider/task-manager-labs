package com.example.lab11;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/imports")
public class Lab11CsvImportController {
    private final JobLauncher launcher;
    private final Job job;
    private final JobExplorer explorer;
    private final TaskCsvImportRunRepository runs;
    private final TaskCsvImportSkipRepository skipped;
    private final String importDirectory;

    public Lab11CsvImportController(
            @Qualifier("lab11JobLauncher") JobLauncher launcher,
            @Qualifier("lab11CsvJob") Job job,
            JobExplorer explorer, TaskCsvImportRunRepository runs,
            TaskCsvImportSkipRepository skipped,
            @Value("${app.lab11.import-dir:./imports/lab11}") String importDirectory) {
        this.launcher = launcher;
        this.job = job;
        this.explorer = explorer;
        this.runs = runs;
        this.skipped = skipped;
        this.importDirectory = importDirectory;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> start(
            @RequestParam String file, @RequestParam(defaultValue = "false") boolean force) throws Exception {
        Path path = safeCsvPath(file);
        String checksum = sha256(path);
        if (!force && runs.existsByChecksum(checksum)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CSV already imported; use force=true");
        }
        TaskCsvImportRun run = new TaskCsvImportRun();
        run.setFilename(file);
        run.setChecksum(checksum);
        run.setRunKey(force ? checksum + ":" + UUID.randomUUID() : checksum);
        run.setStatus("QUEUED");
        try {
            runs.saveAndFlush(run);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CSV already imported", ex);
        }
        var parameters = new JobParametersBuilder()
                .addString("filePath", path.toString())
                .addString("filename", file)
                .addLong("runId", run.getId())
                .addString("executionNonce", UUID.randomUUID().toString())
                .toJobParameters();
        JobExecution execution = launcher.run(job, parameters);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("executionId", execution.getId());
        result.put("importRunId", run.getId());
        result.put("statusUrl", "/api/admin/imports/" + execution.getId());
        return ResponseEntity.accepted().body(result);
    }

    @GetMapping("/{executionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> status(@PathVariable Long executionId) {
        JobExecution execution = explorer.getJobExecution(executionId);
        if (execution == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Execution not found");
        int read = 0, write = 0, filtered = 0, skip = 0;
        for (StepExecution step : execution.getStepExecutions()) {
            read += step.getReadCount();
            write += step.getWriteCount();
            filtered += step.getFilterCount();
            skip += step.getSkipCount();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("executionId", executionId);
        result.put("status", execution.getStatus().name());
        result.put("read", read);
        result.put("write", write);
        result.put("filter", filtered);
        result.put("skip", skip);
        result.put("exitCode", execution.getExitStatus().getExitCode());
        return result;
    }

    @GetMapping("/runs/{runId}/skips")
    @PreAuthorize("hasRole('ADMIN')")
    public java.util.List<TaskCsvImportSkip> skips(@PathVariable Long runId) {
        if (!runs.existsById(runId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found");
        return skipped.findByImportRunIdOrderByRowNumberAsc(runId);
    }

    private Path safeCsvPath(String filename) throws Exception {
        if (filename == null || !filename.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,119}\\.csv")
                || filename.contains("..")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid CSV filename");
        }
        Path directory = Path.of(importDirectory).toAbsolutePath().normalize();
        if (!Files.isDirectory(directory))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CSV import directory not found");
        Path path = directory.resolve(filename).normalize();
        if (!path.getParent().equals(directory) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CSV file not found");
        return path.toRealPath();
    }

    private String sha256(Path path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(path)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) digest.update(buffer, 0, read);
        }
        return HexFormat.of().formatHex(digest.digest());
    }
}
