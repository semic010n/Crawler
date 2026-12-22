package com.esdi.crawler.persistence;

import java.time.Instant;
import java.util.UUID;

import com.esdi.crawler.crawl.ChangedPolicy;
import com.esdi.crawler.crawl.CrawlRunStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "crawl_runs")
public class CrawlRunEntity {

    @Id
    private UUID id;

    @Column(name = "root_path", nullable = false)
    private String rootPath;

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(name = "location_division_id")
    private UUID locationDivisionId;

    @Column(name = "dry_run", nullable = false)
    private boolean dryRun;

    @Enumerated(EnumType.STRING)
    @Column(name = "changed_policy", nullable = false)
    private ChangedPolicy changedPolicy;

    @Column(name = "confirm_missing", nullable = false)
    private boolean confirmMissing;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CrawlRunStatus status;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CrawlRunEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getRootPath() {
        return rootPath;
    }

    public void setRootPath(String rootPath) {
        this.rootPath = rootPath;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    public UUID getLocationDivisionId() {
        return locationDivisionId;
    }

    public void setLocationDivisionId(UUID locationDivisionId) {
        this.locationDivisionId = locationDivisionId;
    }

    public boolean isDryRun() {
        return dryRun;
    }

    public void setDryRun(boolean dryRun) {
        this.dryRun = dryRun;
    }

    public ChangedPolicy getChangedPolicy() {
        return changedPolicy;
    }

    public void setChangedPolicy(ChangedPolicy changedPolicy) {
        this.changedPolicy = changedPolicy;
    }

    public boolean isConfirmMissing() {
        return confirmMissing;
    }

    public void setConfirmMissing(boolean confirmMissing) {
        this.confirmMissing = confirmMissing;
    }

    public CrawlRunStatus getStatus() {
        return status;
    }

    public void setStatus(CrawlRunStatus status) {
        this.status = status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(Instant cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}