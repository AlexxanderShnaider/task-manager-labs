package com.example.lab11;

public record CsvTaskRow(int lineNumber, String externalKey, String title,
                         String description, String completed) {}
