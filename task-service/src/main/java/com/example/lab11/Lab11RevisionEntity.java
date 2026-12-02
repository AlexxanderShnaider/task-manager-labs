package com.example.lab11;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

@Entity
@Table(name = "lab11_revisions")
@RevisionEntity(Lab11RevisionListener.class)
@Getter
@Setter
public class Lab11RevisionEntity {
    @Id
    @RevisionNumber
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "lab11_revision_generator")
    @SequenceGenerator(name = "lab11_revision_generator", sequenceName = "lab11_revision_seq", allocationSize = 1)
    private Integer id;

    @RevisionTimestamp
    @Column(name = "revision_time", nullable = false)
    private long timestamp;

    @Column(name = "actor", length = 255)
    private String actor;
}
