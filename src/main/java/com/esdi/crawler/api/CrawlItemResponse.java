package com.esdi.crawler.api;

import com.esdi.crawler.crawl.ClassificationStatus;
import com.esdi.crawler.crawl.CrawlItemStatus;
import com.esdi.crawler.crawl.DatasetKind;
import java.time.Instant;
import java.util.UUID;

public record CrawlItemResponse(
        UUID id,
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