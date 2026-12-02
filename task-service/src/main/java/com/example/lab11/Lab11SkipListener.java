package com.example.lab11;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.item.file.FlatFileParseException;

@RequiredArgsConstructor
public class Lab11SkipListener implements SkipListener<CsvTaskRow, CsvTaskChange> {
    private static final Logger log = LoggerFactory.getLogger(Lab11SkipListener.class);
    private final Long importRunId;
    private final TaskCsvImportSkipRepository repository;

    private void skipped(Integer rowNumber, Throwable error) {
        String reason = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        if (reason.length() > 500) reason = reason.substring(0, 500);
        log.warn("LAB11 CSV SKIP row={} reason={}", rowNumber, reason);
        TaskCsvImportSkip record = new TaskCsvImportSkip();
        record.setImportRunId(importRunId);
        record.setRowNumber(rowNumber);
        record.setReason(reason);
        repository.save(record);
    }

    @Override
    public void onSkipInRead(Throwable error) {
        Integer line = error instanceof FlatFileParseException ex ? ex.getLineNumber() : null;
        skipped(line, error);
    }

    @Override
    public void onSkipInProcess(CsvTaskRow item, Throwable error) {
        skipped(item.lineNumber(), error);
    }

    @Override
    public void onSkipInWrite(CsvTaskChange item, Throwable error) {
        skipped(item.row().lineNumber(), error);
    }
}
