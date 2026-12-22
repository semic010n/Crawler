package com.esdi.crawler.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.esdi.crawler.crawl.CrawlItemStatus;

public interface CrawlItemRepository
        extends JpaRepository<CrawlItemEntity, UUID> {

    List<CrawlItemEntity> findByCrawlRunIdAndStatus(
            UUID crawlRunId,
            CrawlItemStatus status);
}