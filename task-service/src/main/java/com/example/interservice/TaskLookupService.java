package com.example.interservice;

import com.example.entity.Task;
import com.example.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaskLookupService {

    private final TaskRepository taskRepository;

    public TaskInfo getTask(long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new TaskLookupNotFoundException(taskId));

        return new TaskInfo(
                task.getId(),
                task.getTitle(),
                task.isCompleted()
        );
    }

    public boolean isCompleted(long taskId) {
        return getTask(taskId).completed();
    }

    public TaskStatistics getStatistics() {
        long total = taskRepository.count();
        long completed = taskRepository.countByCompletedTrue();

        return new TaskStatistics(
                total,
                completed,
                total - completed
        );
    }

    public record TaskInfo(
            long id,
            String title,
            boolean completed
    ) {}

    public record TaskStatistics(
            long total,
            long completed,
            long pending
    ) {}
}
