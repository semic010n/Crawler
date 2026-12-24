package com.esdi.crawler.crawl;

import com.esdi.crawler.integration.EsdiRegistrationClient;
import com.esdi.crawler.integration.EsdiRegistrationClient.RegistrationResponse;
import com.esdi.crawler.persistence.CrawlItemEntity;
import com.esdi.crawler.persistence.CrawlItemRepository;
import com.esdi.crawler.persistence.CrawlRunEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CrawlRegistrationService {

    private final CrawlItemRepository itemRepository;
    private final EsdiRegistrationClient esdiClient;

    public CrawlRegistrationService(
            CrawlItemRepository itemRepository,
            EsdiRegistrationClient esdiClient) {

        this.itemRepository = itemRepository;
        this.esdiClient = esdiClient;
    }

    public void registerDiscovered(CrawlRunEntity crawlRun) {
        List<CrawlItemEntity> items =
                itemRepository.findByCrawlRunIdAndStatus(
                        crawlRun.getId(),
                        CrawlItemStatus.DISCOVERED);

        for (CrawlItemEntity item : items) {
            registerOne(crawlRun, item);
        }
    }

    private void registerOne(
            CrawlRunEntity crawlRun,
            CrawlItemEntity item) {

        item.setAttempts(item.getAttempts() + 1);
        item.setUpdatedAt(Instant.now());
        itemRepository.saveAndFlush(item);

        try {
            RegistrationResponse response = esdiClient.register(
                    item.getRelativePath(),
                    crawlRun.getCategoryId(),
                    crawlRun.getLocationDivisionId());

            if (response.resourceId() == null
                    || response.registrationStatus() == null) {
                throw new IllegalStateException(
                        "ESDI returned an incomplete registration response");
            }

            switch (response.registrationStatus()) {
                case "PENDING_REVIEW" -> {
                    if (response.intakeId() == null) {
                        throw new IllegalStateException(
                                "ESDI returned no intake ID for a review item");
                    }

                    item.setClassificationStatus(
                            ClassificationStatus.NEEDS_CLASSIFICATION);
                }

                case "REGISTERED", "PROMOTED" -> {
                    if (response.datasetId() == null) {
                        throw new IllegalStateException(
                                "ESDI returned no dataset ID for a registered item");
                    }

                    item.setClassificationStatus(
                            ClassificationStatus.CLASSIFIED);
                }

                default -> throw new IllegalStateException(
                        "Unexpected ESDI registration status: "
                                + response.registrationStatus());
            }

            item.setResourceId(response.resourceId());
            item.setDatasetId(response.datasetId());
            item.setIntakeId(response.intakeId());
            item.setStatus(response.created()
                    ? CrawlItemStatus.REGISTERED
                    : CrawlItemStatus.SKIPPED_EXISTING);
            item.setErrorMessage(null);

        } catch (RuntimeException exception) {
            item.setStatus(CrawlItemStatus.FAILED);
            item.setErrorMessage(safeMessage(exception));
        }

        item.setUpdatedAt(Instant.now());
        itemRepository.saveAndFlush(item);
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