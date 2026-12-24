package com.esdi.crawler.crawl;

import java.io.IOException;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.esdi.crawler.persistence.CrawlRunEntity;
import com.esdi.crawler.persistence.CrawlRunRepository;

@Service
public class CrawlExecutionService {

    private final CrawlRunRepository crawlRunRepository;
    private final CrawlRunStateService crawlRunStateService;
    private final CrawlItemRecorder crawlItemRecorder;
    private final DatasetScanner datasetScanner;
    private final CrawlRegistrationService crawlRegistrationService;

    public CrawlExecutionService(
            CrawlRunRepository crawlRunRepository,
            CrawlRunStateService crawlRunStateService,
            CrawlItemRecorder crawlItemRecorder,
            DatasetScanner datasetScanner,
            CrawlRegistrationService crawlRegistrationService) {

        this.crawlRunRepository = crawlRunRepository;
        this.crawlRunStateService = crawlRunStateService;
        this.crawlItemRecorder = crawlItemRecorder;
        this.datasetScanner = datasetScanner;
        this.crawlRegistrationService = crawlRegistrationService;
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

            

            datasetScanner.scan(
                    crawlRun.getRootPath(),
                    candidate -> crawlItemRecorder.record(
                            crawlId,
                            candidate));

                            if (!crawlRun.isDryRun()) {
    crawlRegistrationService.registerDiscovered(crawlRun);
}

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