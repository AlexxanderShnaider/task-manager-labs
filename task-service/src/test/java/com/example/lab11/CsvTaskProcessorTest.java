package com.example.lab11;

import com.example.entity.Task;
import com.example.repository.TaskRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CsvTaskProcessorTest {
    private final TaskRepository repository = mock(TaskRepository.class);
    private final CsvTaskProcessor processor = new CsvTaskProcessor(repository);

    @Test
    void createsNewTask() {
        when(repository.findByExternalKey("key1")).thenReturn(Optional.empty());
        CsvTaskChange change = processor.process(new CsvTaskRow(2, "key1", "Imported", "detail", "true"));
        assertEquals("key1", change.task().getExternalKey());
        assertTrue(change.task().isCompleted());
    }

    @Test
    void filtersUnchangedTask() {
        Task task = new Task(1L, "Same", "detail", true);
        task.setExternalKey("key2");
        when(repository.findByExternalKey("key2")).thenReturn(Optional.of(task));
        assertNull(processor.process(new CsvTaskRow(3, "key2", "Same", "detail", "true")));
    }

    @Test
    void modifiesExistingTask() {
        Task task = new Task(2L, "Before", "detail", false);
        task.setExternalKey("key3");
        when(repository.findByExternalKey("key3")).thenReturn(Optional.of(task));
        assertEquals("After", processor.process(
                new CsvTaskRow(4, "key3", "After", "detail", "true")).task().getTitle());
        assertTrue(task.isCompleted());
    }

    @Test
    void rejectsInvalidFlagWithLineNumber() {
        var ex = assertThrows(InvalidCsvTaskRowException.class,
                () -> processor.process(new CsvTaskRow(6, "key4", "Task", "detail", "wrong")));
        assertEquals(6, ex.getLineNumber());
    }

    @Test
    void rejectsRepeatedKeyWithinOneFile() {
        when(repository.findByExternalKey("key5")).thenReturn(Optional.empty());
        processor.process(new CsvTaskRow(2, "key5", "First", "detail", "false"));
        assertThrows(InvalidCsvTaskRowException.class,
                () -> processor.process(new CsvTaskRow(3, "key5", "Second", "detail", "false")));
    }
}
