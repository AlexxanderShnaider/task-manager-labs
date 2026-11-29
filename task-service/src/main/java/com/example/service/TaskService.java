package com.example.service;

import java.util.List;
import java.util.stream.Collectors;

import com.example.annotation.MeasureTaskDuration;
import com.example.annotation.RequirePositiveTaskId;
import com.example.annotation.TaskAudit;
import com.example.dto.TaskDto;
import com.example.entity.Task;
import com.example.mapper.TaskMapper;
import com.example.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.messaging.TaskEventOutbox;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;
    private final TaskEventOutbox eventOutbox;

    @MeasureTaskDuration
    public List<TaskDto> getAllTasks() {
        return taskRepository.findAll().stream()
                .map(taskMapper::toDto)
                .collect(Collectors.toList());
    }

    @RequirePositiveTaskId
    public TaskDto getTaskById(Long id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Task with ID " + id + " not found"));

        return taskMapper.toDto(task);
    }

    @Transactional
    @TaskAudit("CREATED")
    public TaskDto createTask(TaskDto taskDto) {
        Task task = taskMapper.toEntity(taskDto);
        Task savedTask = taskRepository.save(task);
        eventOutbox.record("TASK_CREATED", savedTask);

        return taskMapper.toDto(savedTask);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    @RequirePositiveTaskId
    @TaskAudit("UPDATED")
    public TaskDto updateTask(Long id, TaskDto taskDto) {
        Task existingTask = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Task with ID " + id + " not found"));

        existingTask.setTitle(taskDto.getTitle());
        existingTask.setDescription(taskDto.getDescription());
        existingTask.setCompleted(taskDto.isCompleted());

        Task updatedTask = taskRepository.save(existingTask);
        eventOutbox.record("TASK_UPDATED", updatedTask);

        return taskMapper.toDto(updatedTask);
    }

    @Transactional
    @RequirePositiveTaskId
    @TaskAudit("DELETED")
    public void deleteTask(Long id) {
        taskRepository.deleteById(id);
        eventOutbox.record("TASK_DELETED", id, null);
    }
}