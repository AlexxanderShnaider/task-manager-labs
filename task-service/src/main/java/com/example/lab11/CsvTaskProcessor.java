package com.example.lab11;

import com.example.entity.Task;
import com.example.repository.TaskRepository;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.core.ChunkListener;
import org.springframework.batch.core.scope.context.ChunkContext;

public class CsvTaskProcessor implements ItemProcessor<CsvTaskRow, CsvTaskChange>, ChunkListener {
    private final TaskRepository repository;
    private final Set<String> seen = new HashSet<>();

    @Override
    public void beforeChunk(ChunkContext context) {
        seen.clear();
    }

    public CsvTaskProcessor(TaskRepository repository) {
        this.repository = repository;
    }

    @Override
    public CsvTaskChange process(CsvTaskRow row) {
        String key = row.externalKey().trim();
        String title = row.title().trim();
        String description = row.description();
        String completed = row.completed().trim().toLowerCase(java.util.Locale.ROOT);

        if (key.isBlank() || key.length() > 100 || !key.matches("[A-Za-z0-9_-]+"))
            throw new InvalidCsvTaskRowException(row.lineNumber(), "Invalid externalKey");
        if (title.isBlank() || title.length() > 255)
            throw new InvalidCsvTaskRowException(row.lineNumber(), "Invalid task title");
        if (!completed.equals("true") && !completed.equals("false"))
            throw new InvalidCsvTaskRowException(row.lineNumber(), "completed must be true or false");
        if (!seen.add(key))
            throw new InvalidCsvTaskRowException(row.lineNumber(), "Duplicate externalKey in CSV: " + key);

        boolean done = Boolean.parseBoolean(completed);
        Task task = repository.findByExternalKey(key).orElse(null);
        if (task == null) {
            task = new Task(null, title, description, done);
            task.setExternalKey(key);
        } else {
            if (Objects.equals(task.getTitle(), title)
                    && Objects.equals(task.getDescription(), description)
                    && task.isCompleted() == done) return null;
            task.setTitle(title);
            task.setDescription(description);
            task.setCompleted(done);
        }
        return new CsvTaskChange(row, task);
    }
}
