package com.example.lab12;

import java.util.List;
import lombok.Getter;

@Getter
public class ReportDocument {
    private final String title;
    private final String generatedAt;
    private final String zone;
    private final List<TaskPrintRow> rows;
    private final int total;
    private final long completed;
    private final long pending;

    public ReportDocument(String title, String generatedAt, String zone, List<TaskPrintRow> rows) {
        this.title = title;
        this.generatedAt = generatedAt;
        this.zone = zone;
        this.rows = List.copyOf(rows);
        this.total = rows.size();
        this.completed = rows.stream().filter(TaskPrintRow::isCompleted).count();
        this.pending = total - completed;
    }
}
