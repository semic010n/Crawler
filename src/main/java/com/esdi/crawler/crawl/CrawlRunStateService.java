package com.esdi.crawler.crawl;

import com.esdi.crawler.persistence.CrawlRunEntity;
import com.esdi.crawler.persistence.CrawlRunRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CrawlRunStateService {

    private final CrawlRunRepository crawlRunRepository;

    public CrawlRunStateService(
            CrawlRunRepository crawlRunRepository) {

        this.crawlRunRepository = crawlRunRepository;
    }

    @Transactional
    public boolean markRunning(UUID crawlId) {
        return crawlRunRepository.markRunning(
                crawlId,
                CrawlRunStatus.PENDING,
                CrawlRunStatus.RUNNING,
                Instant.now()) == 1;
    }

    @Transactional
    public void markCompleted(UUID crawlId) {
        CrawlRunEntity crawlRun = getRequired(crawlId);

        crawlRun.setStatus(CrawlRunStatus.COMPLETED);
        crawlRun.setCompletedAt(Instant.now());
        crawlRun.setUpdatedAt(Instant.now());

        crawlRunRepository.save(crawlRun);
    }

    @Transactional
    public void markFailed(
            UUID crawlId,
            String errorMessage) {

        CrawlRunEntity crawlRun = getRequired(crawlId);

        crawlRun.setStatus(CrawlRunStatus.FAILED);
        crawlRun.setErrorMessage(errorMessage);
        crawlRun.setCompletedAt(Instant.now());
        crawlRun.setUpdatedAt(Instant.now());

        crawlRunRepository.save(crawlRun);
    }

    private CrawlRunEntity getRequired(UUID crawlId) {
        return crawlRunRepository.findById(crawlId)
                .orElseThrow(() -> new IllegalStateException(
                        "Crawl not found: " + crawlId));
    }
}