package com.esdi.crawler.persistence;

import java.time.Instant;
import java.util.UUID;

import com.esdi.crawler.crawl.ClassificationStatus;
import com.esdi.crawler.crawl.CrawlItemStatus;
import com.esdi.crawler.crawl.DatasetKind;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "crawl_items")
public class CrawlItemEntity {

    @Id
    private UUID id;

    @Column(name = "crawl_run_id", nullable = false)
    private UUID crawlRunId;

    @Column(name = "relative_path", nullable = false)
    private String relativePath;

    @Enumerated(EnumType.STRING)
    @Column(name = "dataset_kind", nullable = false)
    private DatasetKind datasetKind;

    @Column(nullable = false)
    private String fingerprint;

    @Column(name = "total_size_bytes", nullable = false)
    private long totalSizeBytes;

    @Column(name = "latest_modified_at", nullable = false)
    private Instant latestModifiedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CrawlItemStatus status;

    @Column(name = "resource_id")
    private UUID resourceId;

    @Column(name = "dataset_id")
    private Long datasetId;

    @Column(name = "intake_id")
    private UUID intakeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "classification_status")
    private ClassificationStatus classificationStatus;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public CrawlItemEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCrawlRunId() {
        return crawlRunId;
    }

    public void setCrawlRunId(UUID crawlRunId) {
        this.crawlRunId = crawlRunId;
    }

    public String getRelativePath() {
        return relativePath;
    }

    public void setRelativePath(String relativePath) {
        this.relativePath = relativePath;
    }

    public DatasetKind getDatasetKind() {
        return datasetKind;
    }

    public void setDatasetKind(DatasetKind datasetKind) {
        this.datasetKind = datasetKind;
    }

    public String getFingerprint() {
        return fingerprint;
    }

    public void setFingerprint(String fingerprint) {
        this.fingerprint = fingerprint;
    }

    public long getTotalSizeBytes() {
        return totalSizeBytes;
    }

    public void setTotalSizeBytes(long totalSizeBytes) {
        this.totalSizeBytes = totalSizeBytes;
    }

    public Instant getLatestModifiedAt() {
        return latestModifiedAt;
    }

    public void setLatestModifiedAt(Instant latestModifiedAt) {
        this.latestModifiedAt = latestModifiedAt;
    }

    public CrawlItemStatus getStatus() {
        return status;
    }

    public void setStatus(CrawlItemStatus status) {
        this.status = status;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public void setResourceId(UUID resourceId) {
        this.resourceId = resourceId;
    }

    public Long getDatasetId() {
        return datasetId;
    }

    public void setDatasetId(Long datasetId) {
        this.datasetId = datasetId;
    }

    public ClassificationStatus getClassificationStatus() {
        return classificationStatus;
    }

    public void setClassificationStatus(
            ClassificationStatus classificationStatus) {

        this.classificationStatus = classificationStatus;
    }

    public int getAttempts() {
        return attempts;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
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

    public UUID getIntakeId() {
        return intakeId;
    }

    public void setIntakeId(UUID intakeId) {
        this.intakeId = intakeId;
    }
}