package com.esdi.crawler.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.esdi.crawler.crawl.CrawlRunStatus;

public interface CrawlRunRepository
        extends JpaRepository<CrawlRunEntity, UUID> {

    List<CrawlRunEntity> findByStatus(
            CrawlRunStatus status);

    boolean existsByStatusIn(
            Collection<CrawlRunStatus> statuses);
}