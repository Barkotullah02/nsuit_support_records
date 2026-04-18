package com.example.itsupport.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDateTime;

/**
 * Represents a configurable support-record status (e.g. OPEN, IN_PROGRESS).
 * Stored in the `record_statuses` table; code is the value saved in support_records.status.
 */
@Entity
@Table(name = "record_statuses")
public class RecordStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Status code is required")
    @Pattern(regexp = "^[A-Z0-9_]{1,50}$", message = "Code must be uppercase letters, digits or underscores only")
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;                    // e.g. "OPEN", "PENDING_REVIEW"

    @NotBlank(message = "Display label is required")
    @Column(name = "label", nullable = false, length = 100)
    private String label;                   // e.g. "Open", "Pending Review"

    @Column(name = "badge_bg", nullable = false, length = 20)
    private String badgeBg = "#e2e8f0";     // badge background hex

    @Column(name = "badge_text", nullable = false, length = 20)
    private String badgeText = "#475569";   // badge text hex

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() { createdAt = updatedAt = LocalDateTime.now(); }

    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }

    public RecordStatus() {}

    // Getters & setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code != null ? code.toUpperCase().trim() : null; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getBadgeBg() { return badgeBg; }
    public void setBadgeBg(String badgeBg) { this.badgeBg = badgeBg; }

    public String getBadgeText() { return badgeText; }
    public void setBadgeText(String badgeText) { this.badgeText = badgeText; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
