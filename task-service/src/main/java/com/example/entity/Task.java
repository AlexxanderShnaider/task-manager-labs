package com.example.entity;

import jakarta.persistence.*;
import com.example.lab11.AuditedFields;
import org.hibernate.envers.Audited;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Audited
@Table(name = "tasks")
@Data
@NoArgsConstructor
public class Task extends AuditedFields {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private boolean completed = false;

    @Column(name = "external_key", length = 100, unique = true)
    private String externalKey;

    public Task(Long id, String title, String description, boolean completed) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.completed = completed;
    }
}
