package com.esdi.crawler.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackedDatasetRepository
        extends JpaRepository<TrackedDatasetEntity, String> {
}