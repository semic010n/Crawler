package com.esdi.crawler.persistence;

import com.esdi.crawler.crawl.CrawlRunStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CrawlRunRepository
        extends JpaRepository<CrawlRunEntity, UUID> {

    List<CrawlRunEntity> findByStatus(
            CrawlRunStatus status);

    boolean existsByStatusIn(
            Collection<CrawlRunStatus> statuses);

    @Modifying
    @Query("""
            update CrawlRunEntity crawlRun
            set crawlRun.status = :running,
                crawlRun.updatedAt = :updatedAt
            where crawlRun.id = :id
              and crawlRun.status = :pending
            """)
    int markRunning(
            @Param("id") UUID id,
            @Param("pending") CrawlRunStatus pending,
            @Param("running") CrawlRunStatus running,
            @Param("updatedAt") Instant updatedAt);

    @Override
    Optional<CrawlRunEntity> findById(UUID id);
}