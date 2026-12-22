package com.esdi.crawler.crawl;

import java.time.Instant;

public record DatasetCandidate(
        String relativePath,
        DatasetKind datasetKind,
        String fingerprint,
        long totalSizeBytes,
        Instant latestModifiedAt,
        boolean stable) {
}