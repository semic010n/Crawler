package com.esdi.crawler.crawl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.esdi.crawler.api.CrawlRunResponse;
import com.esdi.crawler.api.CreateCrawlRequest;
import com.esdi.crawler.config.CrawlerProperties;
import com.esdi.crawler.persistence.CrawlRunEntity;
import com.esdi.crawler.persistence.CrawlRunRepository;

@Service
public class CrawlRunService {

        private final CrawlRunRepository crawlRunRepository;
        private final CrawlerProperties properties;
        private final CrawlWorker crawlWorker;

        public CrawlRunService(
                        CrawlRunRepository crawlRunRepository,
                        CrawlerProperties properties,
                        CrawlWorker crawlWorker) {

                this.crawlRunRepository = crawlRunRepository;
                this.properties = properties;
                this.crawlWorker = crawlWorker;
        }

        @Transactional
        public CrawlRunResponse create(
                        CreateCrawlRequest request) {

                ensureNoActiveCrawl();

                String root = resolveRoot(request.root());
                Instant now = Instant.now();

                CrawlRunEntity crawlRun = new CrawlRunEntity();

                crawlRun.setId(UUID.randomUUID());
                crawlRun.setRootPath(root);
                crawlRun.setCategoryId(request.categoryId());
                crawlRun.setLocationDivisionId(
                                request.locationDivisionId());
                crawlRun.setDryRun(!Boolean.FALSE.equals(request.dryRun()));

                crawlRun.setChangedPolicy(
                                request.changedPolicy() == null
                                                ? ChangedPolicy.REPORT
                                                : request.changedPolicy());

                crawlRun.setConfirmMissing(Boolean.TRUE.equals(
                                request.confirmMissing()));

                crawlRun.setStatus(CrawlRunStatus.PENDING);
                crawlRun.setStartedAt(now);
                crawlRun.setCreatedAt(now);
                crawlRun.setUpdatedAt(now);

                try {
                        crawlRunRepository.saveAndFlush(crawlRun);

                } catch (DataIntegrityViolationException exception) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Another crawl is already active.",
                                        exception);
                }

                submitAfterCommit(crawlRun.getId());

                return toResponse(crawlRun);
        }

        @Transactional(readOnly = true)
        public CrawlRunResponse get(UUID crawlId) {
                CrawlRunEntity crawlRun = crawlRunRepository
                                .findById(crawlId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Crawl not found: " + crawlId));

                return toResponse(crawlRun);
        }

        @Transactional
        public CrawlRunResponse resume(UUID crawlId) {
                CrawlRunEntity crawlRun = crawlRunRepository
                                .findById(crawlId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Crawl not found: " + crawlId));

                if (crawlRun.getStatus() != CrawlRunStatus.PENDING) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Only a pending crawl can be resumed.");
                }

                submitAfterCommit(crawlId);

                return toResponse(crawlRun);
        }

        private void submitAfterCommit(UUID crawlId) {
                TransactionSynchronizationManager
                                .registerSynchronization(
                                                new TransactionSynchronization() {
                                                        @Override
                                                        public void afterCommit() {
                                                                crawlWorker.submit(crawlId);
                                                        }
                                                });
        }

        private void ensureNoActiveCrawl() {
                boolean activeCrawlExists = crawlRunRepository
                                .existsByStatusIn(List.of(
                                                CrawlRunStatus.PENDING,
                                                CrawlRunStatus.RUNNING));

                if (activeCrawlExists) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Another crawl is already active.");
                }
        }

        private String resolveRoot(String requestedRoot) {
                String rootText = requestedRoot == null
                                || requestedRoot.isBlank()
                                                ? "."
                                                : requestedRoot.trim();

                Path relativeRoot = Path.of(rootText);

                if (relativeRoot.isAbsolute()) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "root must be relative to datasets.");
                }

                Path datasetsDirectory = properties.dataDir()
                                .resolve("datasets")
                                .toAbsolutePath()
                                .normalize();

                Path selectedDirectory = datasetsDirectory
                                .resolve(relativeRoot)
                                .normalize();

                if (!selectedDirectory.startsWith(datasetsDirectory)) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "root must stay inside datasets.");
                }

                try {
                        Path realDatasetsDirectory = datasetsDirectory.toRealPath();

                        Path realSelectedDirectory = selectedDirectory.toRealPath();

                        if (!realSelectedDirectory.startsWith(
                                        realDatasetsDirectory)) {

                                throw new ResponseStatusException(
                                                HttpStatus.BAD_REQUEST,
                                                "root must not escape datasets through a symlink.");
                        }

                        if (!Files.isDirectory(realSelectedDirectory)
                                        || !Files.isReadable(realSelectedDirectory)) {

                                throw new ResponseStatusException(
                                                HttpStatus.BAD_REQUEST,
                                                "root must be a readable directory.");
                        }

                        String normalizedRoot = realDatasetsDirectory
                                        .relativize(realSelectedDirectory)
                                        .toString()
                                        .replace('\\', '/');

                        return normalizedRoot.isBlank()
                                        ? "."
                                        : normalizedRoot;

                } catch (IOException exception) {
                        throw new ResponseStatusException(
                                        HttpStatus.SERVICE_UNAVAILABLE,
                                        "The datasets directory is unavailable.",
                                        exception);
                }
        }

        private CrawlRunResponse toResponse(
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
}