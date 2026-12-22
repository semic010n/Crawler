package com.esdi.crawler.crawl;

public enum CrawlItemStatus {
    DISCOVERED,
    REGISTERED,
    DONE,
    FAILED,
    SKIPPED_EXISTING,
    SKIPPED_UNSTABLE,
    IGNORED,
    CHANGED,
    MISSING
}