package com.esdi.crawler.crawl;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.esdi.crawler.api.CrawlDetailsResponse;
import com.esdi.crawler.api.CrawlItemPageResponse;
import com.esdi.crawler.api.CrawlItemResponse;
import com.esdi.crawler.api.CrawlRunResponse;
import com.esdi.crawler.persistence.CrawlItemEntity;
import com.esdi.crawler.persistence.CrawlItemRepository;
import com.esdi.crawler.persistence.CrawlRunEntity;
import com.esdi.crawler.persistence.CrawlRunRepository;

@Service
@Transactional(readOnly = true)
public class CrawlQueryService {

        private final CrawlRunRepository crawlRunRepository;
        private final CrawlItemRepository crawlItemRepository;

        public CrawlQueryService(
                        CrawlRunRepository crawlRunRepository,
                        CrawlItemRepository crawlItemRepository) {

                this.crawlRunRepository = crawlRunRepository;
                this.crawlItemRepository = crawlItemRepository;
        }

        public CrawlDetailsResponse getDetails(
                        UUID crawlId) {

                CrawlRunEntity crawlRun = getCrawlRun(crawlId);

                Map<String, Long> totals = new LinkedHashMap<>();

                for (CrawlItemStatus status : CrawlItemStatus.values()) {
                        totals.put(
                                        status.name(),
                                        crawlItemRepository
                                                        .countByCrawlRunIdAndStatus(
                                                                        crawlId,
                                                                        status));
                }

                return new CrawlDetailsResponse(
                                toRunResponse(crawlRun),
                                totals);
        }

        public CrawlItemPageResponse getItems(
                        UUID crawlId,
                        CrawlItemStatus status,
                        int page,
                        int size) {

                getCrawlRun(crawlId);

                Page<CrawlItemEntity> items = status == null
                                ? crawlItemRepository.findByCrawlRunId(
                                                crawlId,
                                                PageRequest.of(page, size))
                                : crawlItemRepository
                                                .findByCrawlRunIdAndStatus(
                                                                crawlId,
                                                                status,
                                                                PageRequest.of(page, size));

                return new CrawlItemPageResponse(
                                items.getContent()
                                                .stream()
                                                .map(this::toItemResponse)
                                                .toList(),
                                items.getNumber(),
                                items.getSize(),
                                items.getTotalElements(),
                                items.getTotalPages());
        }

        private CrawlRunEntity getCrawlRun(UUID crawlId) {
                return crawlRunRepository.findById(crawlId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Crawl not found: " + crawlId));
        }

        private CrawlRunResponse toRunResponse(
                        CrawlRunEntity crawlRun) {

                String root = crawlRun.getRootPath() == null
                                || crawlRun.getRootPath().isBlank()
                                                ? "."
                                                : crawlRun.getRootPath();

                return new CrawlRunResponse(
                                crawlRun.getId(),
                                root,
                                crawlRun.getCategoryId(),
                                crawlRun.getLocationDivisionId(),
                                crawlRun.isDryRun(),
                                crawlRun.getChangedPolicy(),
                                crawlRun.isConfirmMissing(),
                                crawlRun.getStatus(),
                                crawlRun.getStartedAt());
        }

        private CrawlItemResponse toItemResponse(
                        CrawlItemEntity item) {

                return new CrawlItemResponse(
                                item.getId(),
                                item.getIntakeId(),
                                item.getRelativePath(),
                                item.getDatasetKind(),
                                item.getFingerprint(),
                                item.getTotalSizeBytes(),
                                item.getLatestModifiedAt(),
                                item.getStatus(),
                                item.getResourceId(),
                                item.getDatasetId(),
                                item.getClassificationStatus(),
                                item.getAttempts(),
                                item.getErrorMessage());
        }
}