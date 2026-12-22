CREATE TABLE crawl_runs (
    id                    uuid PRIMARY KEY,

    root_path             varchar(1000) NOT NULL,

    category_id           uuid,
    location_division_id  uuid,

    dry_run               boolean NOT NULL DEFAULT false,
    changed_policy        varchar(20) NOT NULL DEFAULT 'REPORT',
    confirm_missing       boolean NOT NULL DEFAULT false,

    status                varchar(30) NOT NULL,

    error_message         text,

    started_at            timestamptz NOT NULL,
    completed_at          timestamptz,
    cancelled_at          timestamptz,

    created_at            timestamptz NOT NULL,
    updated_at            timestamptz NOT NULL,

    CONSTRAINT ck_crawl_runs_changed_policy
        CHECK (changed_policy IN ('REPORT', 'REPROCESS')),

    CONSTRAINT ck_crawl_runs_status
        CHECK (status IN (
            'PENDING',
            'RUNNING',
            'COMPLETED',
            'FAILED',
            'CANCELLED'
        ))
);


CREATE TABLE tracked_datasets (
    relative_path          varchar(2000) PRIMARY KEY,

    dataset_kind           varchar(30) NOT NULL,
    fingerprint            varchar(200) NOT NULL,

    total_size_bytes       bigint NOT NULL,
    latest_modified_at     timestamptz NOT NULL,

    resource_id            uuid,
    dataset_id             bigint,

    classification_status  varchar(30),
    availability           varchar(20) NOT NULL DEFAULT 'AVAILABLE',

    last_seen_at           timestamptz NOT NULL,
    missing_since          timestamptz,

    created_at             timestamptz NOT NULL,
    updated_at             timestamptz NOT NULL,

    CONSTRAINT ck_tracked_datasets_kind
        CHECK (dataset_kind IN (
            'SINGLE_FILE',
            'SHAPEFILE',
            'FILE_GEODATABASE'
        )),

    CONSTRAINT ck_tracked_datasets_classification_status
        CHECK (
            classification_status IS NULL
            OR classification_status IN (
                'CLASSIFIED',
                'NEEDS_CLASSIFICATION'
            )
        ),

    CONSTRAINT ck_tracked_datasets_availability
        CHECK (availability IN ('AVAILABLE', 'MISSING'))
);


CREATE TABLE crawl_items (
    id                    uuid PRIMARY KEY,

    crawl_run_id          uuid NOT NULL
        REFERENCES crawl_runs(id)
        ON DELETE CASCADE,

    relative_path         varchar(2000) NOT NULL,

    dataset_kind          varchar(30) NOT NULL,
    fingerprint           varchar(200) NOT NULL,

    total_size_bytes      bigint NOT NULL,
    latest_modified_at    timestamptz NOT NULL,

    status                varchar(30) NOT NULL,

    resource_id           uuid,
    dataset_id            bigint,

    classification_status varchar(30),

    attempts              integer NOT NULL DEFAULT 0,
    error_message         text,

    created_at            timestamptz NOT NULL,
    updated_at            timestamptz NOT NULL,

    CONSTRAINT uq_crawl_items_run_path
        UNIQUE (crawl_run_id, relative_path),

    CONSTRAINT ck_crawl_items_kind
        CHECK (dataset_kind IN (
            'SINGLE_FILE',
            'SHAPEFILE',
            'FILE_GEODATABASE'
        )),

    CONSTRAINT ck_crawl_items_status
        CHECK (status IN (
            'DISCOVERED',
            'REGISTERED',
            'DONE',
            'FAILED',
            'SKIPPED_EXISTING',
            'SKIPPED_UNSTABLE',
            'IGNORED',
            'CHANGED',
            'MISSING'
        )),

    CONSTRAINT ck_crawl_items_classification_status
        CHECK (
            classification_status IS NULL
            OR classification_status IN (
                'CLASSIFIED',
                'NEEDS_CLASSIFICATION'
            )
        )
);


CREATE INDEX idx_crawl_items_run_status
    ON crawl_items (crawl_run_id, status);

CREATE INDEX idx_crawl_items_relative_path
    ON crawl_items (relative_path);

CREATE INDEX idx_tracked_datasets_availability
    ON tracked_datasets (availability);