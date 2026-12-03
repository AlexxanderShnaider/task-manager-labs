package com.example.lab12;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TaskPrintRow {
    private final long id;
    private final String title;
    private final String description;
    private final String status;
    private final boolean completed;
    private final String createdAt;
    private final String updatedAt;
}
