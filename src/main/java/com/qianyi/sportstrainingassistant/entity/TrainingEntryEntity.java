package com.qianyi.sportstrainingassistant.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "training_entries", indexes = @Index(name = "ix_training_entries_user_kind_date", columnList = "user_id,kind,entry_date"))
public class TrainingEntryEntity {
    public enum Kind { PLAN, WORKOUT }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Kind kind;
    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String payload;
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    protected TrainingEntryEntity() {}
    public TrainingEntryEntity(Long userId, Kind kind, LocalDate date, String payload) {
        this.userId = userId;
        this.kind = kind;
        this.entryDate = date;
        this.payload = payload;
        this.createdAt = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public LocalDate getEntryDate() { return entryDate; }
    public String getPayload() { return payload; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
