package com.esdi.crawler.api;

import com.esdi.crawler.crawl.CrawlItemStatus;
import com.esdi.crawler.crawl.CrawlQueryService;
import com.esdi.crawler.crawl.CrawlRunService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/crawls")
public class CrawlController {

    private final CrawlRunService crawlRunService;
    private final CrawlQueryService crawlQueryService;

    public CrawlController(
            CrawlRunService crawlRunService,
            CrawlQueryService crawlQueryService) {

        this.crawlRunService = crawlRunService;
        this.crawlQueryService = crawlQueryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CrawlRunResponse create(
            @RequestBody CreateCrawlRequest request) {

        return crawlRunService.create(request);
    }

    @GetMapping("/{crawlId}")
    public CrawlDetailsResponse get(
            @PathVariable UUID crawlId) {

        return crawlQueryService.getDetails(crawlId);
    }

    @GetMapping("/{crawlId}/items")
    public CrawlItemPageResponse getItems(
            @PathVariable UUID crawlId,
            @RequestParam(required = false)
            CrawlItemStatus status,
            @RequestParam(defaultValue = "0")
            @Min(0) int page,
            @RequestParam(defaultValue = "20")
            @Min(1) @Max(100) int size) {

        return crawlQueryService.getItems(
                crawlId,
                status,
                page,
                size);
    }

    @PostMapping("/{crawlId}/resume")
    public CrawlRunResponse resume(
            @PathVariable UUID crawlId) {

        return crawlRunService.resume(crawlId);
    }
}