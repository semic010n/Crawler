package com.esdi.crawler.api;

import java.util.UUID;

import com.esdi.crawler.crawl.ChangedPolicy;

public record CreateCrawlRequest(
        String root,
        UUID categoryId,
        UUID locationDivisionId,
        Boolean dryRun,
        ChangedPolicy changedPolicy,
        Boolean confirmMissing) {
}