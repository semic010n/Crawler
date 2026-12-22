package com.esdi.crawler.api;

import java.time.Instant;
import java.util.UUID;

import com.esdi.crawler.crawl.ChangedPolicy;
import com.esdi.crawler.crawl.CrawlRunStatus;

public record CrawlRunResponse(
        UUID id,
        String root,
        UUID categoryId,
        UUID locationDivisionId,
        boolean dryRun,
        ChangedPolicy changedPolicy,
        boolean confirmMissing,
        CrawlRunStatus status,
        Instant startedAt) {
}