package com.esdi.crawler.crawl;

import jakarta.annotation.PreDestroy;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.stereotype.Component;

@Component
public class CrawlWorker {

    private final CrawlExecutionService crawlExecutionService;

    private final ExecutorService executor =
            Executors.newVirtualThreadPerTaskExecutor();

    public CrawlWorker(
            CrawlExecutionService crawlExecutionService) {

        this.crawlExecutionService = crawlExecutionService;
    }

    public void submit(UUID crawlId) {
        executor.submit(() ->
                crawlExecutionService.execute(crawlId));
    }

    @PreDestroy
    public void stop() {
        executor.shutdownNow();
    }
}