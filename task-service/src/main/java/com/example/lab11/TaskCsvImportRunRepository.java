package com.example.lab11;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskCsvImportRunRepository extends JpaRepository<TaskCsvImportRun, Long> {
    boolean existsByChecksum(String checksum);
}
