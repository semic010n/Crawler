package com.esdi.crawler.crawl;

import com.esdi.crawler.persistence.CrawlRunEntity;
import com.esdi.crawler.persistence.CrawlRunRepository;
import java.io.IOException;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CrawlExecutionService {

    private final CrawlRunRepository crawlRunRepository;
    private final CrawlRunStateService crawlRunStateService;
    private final CrawlItemRecorder crawlItemRecorder;
    private final DatasetScanner datasetScanner;

    public CrawlExecutionService(
            CrawlRunRepository crawlRunRepository,
            CrawlRunStateService crawlRunStateService,
            CrawlItemRecorder crawlItemRecorder,
            DatasetScanner datasetScanner) {

        this.crawlRunRepository = crawlRunRepository;
        this.crawlRunStateService = crawlRunStateService;
        this.crawlItemRecorder = crawlItemRecorder;
        this.datasetScanner = datasetScanner;
    }

    public void execute(UUID crawlId) {
        if (!crawlRunStateService.markRunning(crawlId)) {
            return;
        }

        try {
            CrawlRunEntity crawlRun = crawlRunRepository
                    .findById(crawlId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Crawl not found: " + crawlId));

            if (!crawlRun.isDryRun()) {
                throw new IllegalStateException(
                        "Only dry runs are supported at this stage.");
            }

            datasetScanner.scan(
                    crawlRun.getRootPath(),
                    candidate -> crawlItemRecorder.record(
                            crawlId,
                            candidate));

            crawlRunStateService.markCompleted(crawlId);

        } catch (IOException | RuntimeException exception) {
            crawlRunStateService.markFailed(
                    crawlId,
                    safeMessage(exception));
        }
    }

    private String safeMessage(Exception exception) {
        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }

        return message.length() > 1000
                ? message.substring(0, 1000)
                : message;
    }
}