package com.esdi.crawler.persistence;

import com.esdi.crawler.crawl.CrawlItemStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CrawlItemRepository
        extends JpaRepository<CrawlItemEntity, UUID> {

    List<CrawlItemEntity> findByCrawlRunIdAndStatus(
            UUID crawlRunId,
            CrawlItemStatus status);

    long countByCrawlRunIdAndStatus(
            UUID crawlRunId,
            CrawlItemStatus status);

    Page<CrawlItemEntity> findByCrawlRunId(
            UUID crawlRunId,
            Pageable pageable);

    Page<CrawlItemEntity> findByCrawlRunIdAndStatus(
            UUID crawlRunId,
            CrawlItemStatus status,
            Pageable pageable);
}