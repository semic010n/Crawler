package com.esdi.crawler.api;

import java.util.Map;

public record CrawlDetailsResponse(
        CrawlRunResponse crawl,
        Map<String, Long> totals) {
}