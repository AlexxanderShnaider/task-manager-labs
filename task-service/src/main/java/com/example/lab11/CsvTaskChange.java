package com.example.lab11;

import com.example.entity.Task;

public record CsvTaskChange(CsvTaskRow row, Task task) {}
