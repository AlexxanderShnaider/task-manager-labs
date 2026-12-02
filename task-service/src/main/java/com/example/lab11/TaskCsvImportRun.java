package com.example.lab11;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

@Entity
@Table(name = "task_csv_import_runs")
@Audited
@Getter
@Setter
@NoArgsConstructor
public class TaskCsvImportRun extends AuditedFields {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_key", nullable = false, unique = true, length = 110)
    private String runKey;

    @Column(name = "checksum", nullable = false, length = 64)
    private String checksum;

    @Column(name = "filename", nullable = false)
    private String filename;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @NotAudited
    @Column(name = "last_diagnostic", length = 500)
    private String lastDiagnostic;
}
