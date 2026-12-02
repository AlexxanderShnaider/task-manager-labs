package com.example.lab11;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskCsvImportSkipRepository extends JpaRepository<TaskCsvImportSkip, Long> {
    List<TaskCsvImportSkip> findByImportRunIdOrderByRowNumberAsc(Long importRunId);
}
