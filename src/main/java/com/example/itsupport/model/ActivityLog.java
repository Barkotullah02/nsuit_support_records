package com.example.itsupport.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Persists a single audit event: who did what, to which entity, and when.
 * For critical changes (status/role changes) the old and new values are stored.
 */
@Entity
@Table(name = "activity_logs")
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Username of the authenticated user who performed the action. */
    @Column(name = "actor", nullable = false, length = 150)
    private String actor;

    /**
     * Short action code, e.g. RECORD_CREATED, RECORD_STATUS_CHANGED,
     * USER_CREATED, USER_DELETED, SEMESTER_CREATED, etc.
     */
    @Column(name = "action", nullable = false, length = 80)
    private String action;

    /** Class name of the affected entity (e.g. "SupportRecord", "AppUser"). */
    @Column(name = "entity_type", length = 80)
    private String entityType;

    /** String representation of the entity's primary key. */
    @Column(name = "entity_id", length = 80)
    private String entityId;

    /** Human-readable summary of what changed. */
    @Column(name = "detail", columnDefinition = "TEXT")
    private String detail;

    /** Previous value for critical diff events (nullable). */
    @Column(name = "old_value", columnDefinition = "TEXT")
    private String oldValue;

    /** New value for critical diff events (nullable). */
    @Column(name = "new_value", columnDefinition = "TEXT")
    private String newValue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // -- Getters & Setters ----------------------------------------------------

    public Long getId() { return id; }
    public String getActor() { return actor; }
    public void setActor(String actor) { this.actor = actor; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public String getOldValue() { return oldValue; }
    public void setOldValue(String oldValue) { this.oldValue = oldValue; }
    public String getNewValue() { return newValue; }
    public void setNewValue(String newValue) { this.newValue = newValue; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
