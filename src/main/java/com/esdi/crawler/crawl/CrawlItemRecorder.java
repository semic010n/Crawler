package com.esdi.crawler.crawl;

import com.esdi.crawler.persistence.CrawlItemEntity;
import com.esdi.crawler.persistence.CrawlItemRepository;
import com.esdi.crawler.persistence.TrackedDatasetEntity;
import com.esdi.crawler.persistence.TrackedDatasetRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CrawlItemRecorder {

    private final CrawlItemRepository crawlItemRepository;
    private final TrackedDatasetRepository trackedDatasetRepository;

    public CrawlItemRecorder(
            CrawlItemRepository crawlItemRepository,
            TrackedDatasetRepository trackedDatasetRepository) {

        this.crawlItemRepository = crawlItemRepository;
        this.trackedDatasetRepository = trackedDatasetRepository;
    }

    @Transactional
    public void record(
            UUID crawlId,
            DatasetCandidate candidate) {

        Instant now = Instant.now();

        CrawlItemEntity item = new CrawlItemEntity();

        item.setId(UUID.randomUUID());
        item.setCrawlRunId(crawlId);
        item.setRelativePath(candidate.relativePath());
        item.setDatasetKind(candidate.datasetKind());
        item.setFingerprint(candidate.fingerprint());
        item.setTotalSizeBytes(candidate.totalSizeBytes());
        item.setLatestModifiedAt(candidate.latestModifiedAt());
        item.setAttempts(0);
        item.setCreatedAt(now);
        item.setUpdatedAt(now);

        if (!candidate.stable()) {
            item.setStatus(CrawlItemStatus.SKIPPED_UNSTABLE);

        } else {
            TrackedDatasetEntity knownDataset =
                    trackedDatasetRepository
                            .findById(candidate.relativePath())
                            .orElse(null);

            item.setStatus(statusFor(
                    knownDataset,
                    candidate));
        }

        crawlItemRepository.save(item);
    }

    private CrawlItemStatus statusFor(
            TrackedDatasetEntity knownDataset,
            DatasetCandidate candidate) {

        if (knownDataset == null) {
            return CrawlItemStatus.DISCOVERED;
        }

        if (knownDataset.getFingerprint()
                .equals(candidate.fingerprint())) {

            return CrawlItemStatus.SKIPPED_EXISTING;
        }

        return CrawlItemStatus.CHANGED;
    }
}