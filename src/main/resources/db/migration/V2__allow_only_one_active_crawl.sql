CREATE UNIQUE INDEX uq_crawl_runs_one_active
    ON crawl_runs ((1))
    WHERE status IN ('PENDING', 'RUNNING');