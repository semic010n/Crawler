package com.esdi.crawler.persistence;

import java.time.Instant;
import java.util.UUID;

import com.esdi.crawler.crawl.ClassificationStatus;
import com.esdi.crawler.crawl.DatasetAvailability;
import com.esdi.crawler.crawl.DatasetKind;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tracked_datasets")
public class TrackedDatasetEntity {

    @Id
    @Column(name = "relative_path")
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

    @Column(name = "resource_id")
    private UUID resourceId;

    @Column(name = "dataset_id")
    private Long datasetId;

    @Enumerated(EnumType.STRING)
    @Column(name = "classification_status")
    private ClassificationStatus classificationStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DatasetAvailability availability;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    @Column(name = "missing_since")
    private Instant missingSince;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TrackedDatasetEntity() {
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

    public DatasetAvailability getAvailability() {
        return availability;
    }

    public void setAvailability(
            DatasetAvailability availability) {

        this.availability = availability;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void setLastSeenAt(Instant lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }

    public Instant getMissingSince() {
        return missingSince;
    }

    public void setMissingSince(Instant missingSince) {
        this.missingSince = missingSince;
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