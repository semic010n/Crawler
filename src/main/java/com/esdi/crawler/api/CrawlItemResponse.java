package com.esdi.crawler.api;

import java.time.Instant;
import java.util.UUID;

import com.esdi.crawler.crawl.ClassificationStatus;
import com.esdi.crawler.crawl.CrawlItemStatus;
import com.esdi.crawler.crawl.DatasetKind;

public record CrawlItemResponse(
        UUID id,
        UUID intakeId,
        String relativePath,
        DatasetKind datasetKind,
        String fingerprint,
        long totalSizeBytes,
        Instant latestModifiedAt,
        CrawlItemStatus status,
        UUID resourceId,
        Long datasetId,
        ClassificationStatus classificationStatus,
        int attempts,
        String errorMessage) {
}