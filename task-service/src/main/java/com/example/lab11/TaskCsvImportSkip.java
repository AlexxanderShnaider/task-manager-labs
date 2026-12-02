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

@Entity
@Table(name = "task_csv_import_skips")
@Audited
@Getter
@Setter
@NoArgsConstructor
public class TaskCsvImportSkip extends AuditedFields {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "import_run_id", nullable = false)
    private Long importRunId;

    @Column(name = "row_number")
    private Integer rowNumber;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;
}
