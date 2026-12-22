package com.esdi.crawler.api;

import java.util.List;

public record CrawlItemPageResponse(
        List<CrawlItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}