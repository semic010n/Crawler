# Crawler

An **import and sync service** for ESDI. When ESDI is deployed on an environment that
already has a data folder full of geodatasets, the Crawler walks that folder, registers every dataset in ESDI, and triggers COG / preview / thumbnail generation in the Convertor.

The Crawler can be **re-run at any time**. Each run picks up datasets that were added to the
folder since the last run, classifies them with the category given for that run, and reports
datasets that have disappeared. Day-to-day, new datasets still enter the system through
ESDI's normal upload flow.

---

## 1. Where it fits

```
                 ┌──────────────────────────────┐
                 │        DATA_DIR (shared)     │
                 │  datasets/  previews/        │
                 │  thumbnails/  cog/           │
                 └──────────────────────────────┘
                    ▲ read-only      ▲ read/write      ▲ read/write
                    │                │                 │
 ┌──────────┐  REST  ┌──────┐  AMQP  ┌───────────┐
 │ Crawler  │───────▶│ ESDI │───────▶│ Convertor │
 └──────────┘        └──────┘◀───────└───────────┘
      │                  │    callback (status)
      └── own DB         └── ESDI DB
```

Rules of the design:

1. **The Crawler talks only to ESDI.** ESDI is the single owner of datasets and resources.
   The Crawler never writes to ESDI's database and never publishes to RabbitMQ.
2. **The Crawler never talks to Convertor directly.** ESDI publishes the same event it
   publishes after an upload, and Convertor consumes it exactly as it does today.
3. **Files are never copied, moved or deleted.** They stay where they are. The Crawler
   mounts the data folder read-only.
4. **The Crawler has its own database** (PostgreSQL + Flyway, its own `docker compose`)
   to track progress, so a crash never forces a restart from zero.
5. **ESDI decides whether a file is still there at the moment someone uses it** (see
   section 7). The Crawler only helps keep ESDI's records up to date.
6. **The Crawler classifies only what the person running it tells it to.** It never guesses
   a category. Datasets without a category go to `NEEDS_CLASSIFICATION` and an admin
   classifies them in ESDI (see section 4).

---

## 2. Data directory

The Crawler is given the same `DATA_DIR` ESDI and Convertor use:

```
DATA_DIR/
  datasets/      <- the ONLY folder the Crawler scans
  previews/      <- written by Convertor
  thumbnails/    <- written by Convertor
  cog/           <- written by Convertor
```

- All paths stored and sent between services are **relative to `DATA_DIR`**
  (for example `datasets/abc/map.tif`). Moving to another server only changes the
  `DATA_DIR` address.
- Files under `datasets/` may be in any sub-folder structure. They do **not** have to follow
  `datasets/<uuid>/<file>`. ESDI treats `file_path` as an opaque relative path.
- **Datasets do not have to be zip files.** See section 3.2.

---

## 3. How a crawl works

### 3.1 Start

A crawl is started manually, once per environment and again whenever you want to sync:

```
POST /api/v1/crawls
{
  "root": "datasets",
  "categoryId": 12,
  "locationDivisionId": 7,
  "dryRun": false,
  "changedPolicy": "REPORT"
}
```

- `root` must be a sub-path of `datasets` and is checked against a configured allow-list.
  Paths are normalised and symlinks that leave `DATA_DIR` are refused. Setting `root` to a
  sub-folder limits the run to that folder.
- `categoryId` and `locationDivisionId` are **optional** and apply to **all datasets that are
  new in this run**. If they are missing, the new datasets go to `NEEDS_CLASSIFICATION`
  (section 4). The values are validated against ESDI's lists before the run starts, and an
  unknown id stops the run immediately.
- `dryRun: true` discovers and classifies files and reports what would happen
  (new, unchanged, changed, missing, and how many would be classified or sent to
  `NEEDS_CLASSIFICATION`) without calling ESDI.
- `changedPolicy` controls files that were already registered but changed on disk
  (see section 5.3).
- Only one crawl may be active at a time (enforced by a database lock).

### 3.2 Discover: what counts as a dataset

The scanner walks the tree lazily with `Files.walkFileTree` and never loads the whole
listing into memory. The unit it registers is a **dataset**, which can be a single file, a
group of files, or a folder:

| Found | Treated as |
|---|---|
| `.tif` / `.tiff` and other single-file rasters | one raster dataset |
| `.zip` | one dataset (shapefile zip, geodatabase zip, satellite product zip). Entries are listed, not unpacked |
| loose `.shp` with its sidecars (`.dbf`, `.shx`, `.prj`, `.cpg`...) | **one** vector dataset. Sidecars are not separate datasets |
| a `.gdb` **folder** (FileGDB) | **one** dataset. Files inside the folder are not scanned separately |
| other single-file vector or raster formats (for example `.gpkg`, `.geojson`, `.jp2`) | one dataset each |
| sidecars, `.gitkeep`, temporary and hidden files | ignored |

Which formats are accepted is a **configuration list** (`DATASET_EXTENSIONS`), not hard-coded.
The Crawler only decides *what is a dataset and which path represents it*. Reading the
format is ESDI's and Convertor's job, so a format must also be supported by:

- **ESDI**, for metadata extraction (GDAL), and
- **Convertor**, for COG / preview / thumbnail. Anything Convertor cannot process ends as
  `NOT_APPLICABLE` for the COG, but the dataset is still registered in ESDI.

> Before running on real data, list the formats that actually exist in your `datasets`
> folder. Convertor's format detector currently covers GeoTIFF and zip archives.
> Loose shapefiles and `.gdb` folders may need the detector extended, and any other
> format needs both services to support it.

For a dataset made of several files or a folder, the **representative path** sent to ESDI is
the main file (the `.shp`) or the folder itself (the `.gdb`). Its fingerprint covers all of
its parts.

Datasets whose size or modified time changed within the last `STABLE_SECONDS`
(default 60) are skipped and picked up on the next run, as they may still be copying.

### 3.3 Fingerprint and skip

Each dataset gets a fingerprint: `relative path + total size + latest modified time`
(for multi-file and folder datasets, over all their parts). Two layers prevent duplicates:

1. The Crawler's own table has a unique index on the relative path, so the same dataset is
   never processed twice in a run.
2. ESDI's register endpoint is idempotent on `file_path`, backed by a **unique index** on
   `file_path` in the database. If a resource with that path already exists, ESDI returns it
   and creates nothing, even if two requests race.

### 3.4 Register in ESDI

For each new dataset the Crawler calls an internal ESDI endpoint:

```
POST /internal/datasets/register
Authorization: <service API key>
{
  "filePath": "datasets/abc/map.tif",
  "categoryId": 12,
  "locationDivisionId": 7
}
```

`categoryId` and `locationDivisionId` are left out when the run did not provide them.

ESDI then:

1. Checks that `filePath` is relative, inside `datasets/`, and exists.
2. Returns the existing resource if the path is already registered (`created: false`). An
   existing resource is **never reclassified** by this call.
3. Otherwise extracts metadata with its own GDAL code, generates a new `resourceId`,
   creates the resource and dataset records with `file_path` set to the given relative path
   and availability `AVAILABLE`. If the classification is complete it is saved, otherwise the
   dataset is saved as `NEEDS_CLASSIFICATION` (section 4).
4. Publishes the conversion event.

Response:

```
{
  "resourceId": "<uuid>",
  "datasetId": 12345678901,
  "created": true,
  "classificationStatus": "CLASSIFIED"
}
```

`classificationStatus` is `CLASSIFIED` or `NEEDS_CLASSIFICATION`.

The Crawler does not need GDAL, because metadata extraction stays in ESDI.

### 3.5 Convert (handled by ESDI and Convertor)

The event ESDI publishes is the same one used for uploads. It carries the `resourceId`,
the relative file path and, where known, the optional `sourceCrs`. Convertor consumes it,
creates a job, and writes COG, preview and thumbnail into
`cog/`, `previews/` and `thumbnails/` using ESDI's per-resource naming.
Convertor then reports status back to ESDI through its existing callback.

Conversion does **not** depend on classification: a `NEEDS_CLASSIFICATION` dataset is
converted like any other.

If the source has been removed before Convertor gets to it, the job fails with a clear
"source not found" reason and is not retried forever.

> Field names of the event must match what ESDI publishes today. The Crawler does not
> construct the event itself, so no contract change is needed on the Convertor side.

### 3.6 Track and finish

Each item moves through these statuses:

```
DISCOVERED -> REGISTERED -> DONE
     |             |
     +-------------+--> FAILED (error + attempt count)
```

Additional statuses: `SKIPPED_EXISTING` (already known and unchanged),
`SKIPPED_UNSTABLE`, `IGNORED`, `CHANGED`, `MISSING`.

For audit, each run stores the category and location it was started with, and each item
stores the `classificationStatus` ESDI returned.

`GET /api/v1/crawls/{id}` shows totals per status (including how many datasets were
classified and how many went to `NEEDS_CLASSIFICATION`), the current item and the elapsed
time. When no item is left in `DISCOVERED` or retryable `FAILED`, the run is `COMPLETED`.

---

## 4. Classification

Every dataset in ESDI needs a category and a location division. The Crawler does not guess
them. It uses what the person running the crawl supplies.

### 4.1 The rule

| Run started with | New datasets in this run |
|---|---|
| a category (and location division) | registered as `CLASSIFIED` with those values |
| no category | registered as `NEEDS_CLASSIFICATION` |
| a category but no location division | registered as `NEEDS_CLASSIFICATION`, with the category already saved |

A dataset is only `CLASSIFIED` when ESDI has everything it requires. Values that were
supplied are always saved, so the admin only has to fill in what is missing.

### 4.2 What this means in practice

- One run applies **one** category and location to all of its new datasets. If a folder
  contains datasets of different categories, leave the category empty and let an admin sort
  them out, or limit the run to a sub-folder with `root` so each run covers one category.
- Classification applies to **new** datasets only. Re-running with a different category does
  not change datasets that are already registered, including ones still in
  `NEEDS_CLASSIFICATION`. Those are changed only by an admin in ESDI.
- The Crawler never reclassifies anything and never reads classification back from ESDI.

### 4.3 `NEEDS_CLASSIFICATION` in ESDI

This is the holding state for datasets that are registered but not yet categorised:

- Metadata extraction and conversion run normally, so the admin can see previews and
  thumbnails while classifying.
- The datasets are **hidden from regular users** (listings, search and the map) until they
  are classified. Admins see them with a clear "needs classification" marker.
- Admins can filter the list by this status and classify datasets one by one or in bulk
  (select several, set category and location division).
- When the admin saves a complete classification, the dataset becomes `CLASSIFIED` and
  visible to everyone.

---

## 5. Re-running the Crawler

The Crawler is safe to run again and again. A re-run compares the folder with what is
already known and does only the difference.

| What the scan finds | What happens |
|---|---|
| A dataset with a new path | Registered in ESDI with this run's category (or `NEEDS_CLASSIFICATION`) and sent to Convertor (**new**) |
| A known dataset, same fingerprint | `SKIPPED_EXISTING`, nothing is sent |
| A known dataset, different fingerprint | `CHANGED`, see 5.3 |
| A known dataset no longer on disk | `MISSING`, see section 6 |
| A previously `MISSING` dataset that is back | Marked `AVAILABLE` again in ESDI |
| A dataset ESDI uploaded itself | Already registered by path, so it is skipped |

### 5.1 Finding new datasets

"New" means the relative path is not yet registered in ESDI. Datasets uploaded through ESDI
are in the same `datasets` folder but are already registered, so they are skipped naturally.
Nothing needs to be marked or moved in the folder.

### 5.2 Re-running while ESDI is open

The first import is run with uploads closed. Later re-runs can happen while ESDI is in
use, and are made safe by three things: the stable-file check (recent files are left for the
next run), the idempotent register endpoint, and the database unique index on `file_path`.
If you want zero risk, run it when no uploads are happening.

### 5.3 Changed files

If a registered dataset was replaced on disk, the old metadata and derived files no longer
match it. `changedPolicy` decides what to do:

- `REPORT` (default): mark the item `CHANGED` and list it in the run summary. Nothing is
  changed in ESDI. A person decides.
- `REPROCESS` (later phase): ask ESDI to refresh the metadata and re-run Convertor for that
  resource. Its classification is not touched.

---

## 6. Datasets that were removed from the directory

A dataset can be deleted from the folder after ESDI has registered and processed it. ESDI
keeps its metadata record, but the data itself is gone. This must be handled in two places:

### 6.1 In ESDI, at the moment of use (authoritative)

On every request that needs the actual file (download, converting, export, serving the COG
or original, any processing), ESDI checks that the file at `file_path` still exists. If it
does not:

- the resource is marked `MISSING` with a `missing_since` time, and
- ESDI answers with **HTTP 410 Gone** and a clear message:

```
{
  "code": "DATASET_FILE_REMOVED",
  "message": "The data for this dataset has been removed and is no longer available.",
  "datasetId": 12345678901,
  "removedAt": "2026-12-21T10:15:00Z"
}
```

This works immediately, even if the Crawler has never run since the deletion.

**Storage problem vs. removed data.** If the whole `datasets` root is unreachable (for
example the volume is not mounted), ESDI answers **503 Service Unavailable** with a
"storage temporarily unavailable" message instead of claiming the data was removed.

Metadata stays visible in ESDI. Listings can show the availability status (`AVAILABLE` or
`MISSING`) so users see it before they try to download.

> Decision to confirm: previews, thumbnails and COG files generated earlier are not served
> while the resource is `MISSING`, because the user "no longer has access to the data".
> They are not deleted from disk. If you would rather keep showing previews and
> thumbnails, change this in ESDI only.

### 6.2 In the Crawler, during a re-run (keeping records current)

After a **complete** scan (not cancelled, not failed), the Crawler compares what it saw with
what it knows. Datasets that are known but not found are marked `MISSING` in the Crawler and
reported to ESDI:

```
POST /internal/datasets/mark-missing
{ "filePaths": ["datasets/abc/map.tif", "..."] }
```

ESDI sets them to `MISSING` (idempotent). When a file is found again, a later run calls the
same kind of endpoint to restore it to `AVAILABLE`. Availability and classification are
independent: a missing dataset keeps its category, or its `NEEDS_CLASSIFICATION` state.

**Safety against false alarms.** An unmounted or empty volume would make everything look
deleted. So the Crawler:

- refuses to mark anything missing if `DATA_DIR/datasets` is not readable or looks empty, and
- aborts the missing step if more than `MAX_MISSING_PERCENT` (default 20%) of known datasets
  would be marked missing in one run, unless the run is started with `"confirmMissing": true`.

The Crawler never deletes anything from ESDI's database or from disk.

---

## 7. What changes in each service

| Service | Change |
|---|---|
| ESDI | Idempotent `POST /internal/datasets/register` accepting optional `categoryId` and `locationDivisionId`. Unique index on `file_path`. **Classification state** (`CLASSIFIED` / `NEEDS_CLASSIFICATION`), which means category and location division must be allowed to be empty while a dataset waits. Hide `NEEDS_CLASSIFICATION` datasets from regular users. Admin filter and bulk classify. Availability fields on the resource (`availability`, `missing_since`). File-exists check on download and any use, answering 410 with `DATASET_FILE_REMOVED` (or 503 if storage is unreachable). `POST /internal/datasets/mark-missing` (and restore). Lookup endpoints so the Crawler can validate category and location ids. API key auth for internal endpoints |
| Convertor | No contract change. Make sure the detector handles the formats that exist in `datasets` (loose shapefiles, `.gdb` folders). Fail a job cleanly with "source not found" if the file is gone |
| Crawler | New: scanner, ESDI client, throttling, status tracking, per-run classification and validation, re-run comparison, missing-dataset reporting |

---

## 8. Efficiency and safety

**Bounded concurrency.** A small worker pool (default 3, virtual threads on Java 21) limits
parallel calls to ESDI. Metadata extraction in ESDI is the heavy part.

**Backpressure.** Before submitting more work the Crawler reads the depth of the Convertor
queue from the RabbitMQ management API (read-only) and pauses while it is above
`MAX_QUEUE_DEPTH`. This is the only direct contact the Crawler has with RabbitMQ, and it
is read-only. Without it, thousands of files would flood the broker and the Convertor.

**Retries.** Failed calls to ESDI are retried with exponential backoff
(Resilience4j), and a circuit breaker stops the run from hammering ESDI if it is down.
One broken file never stops the crawl: it is marked `FAILED` with the reason and can be
retried with `POST /api/v1/crawls/{id}/retry-failed`. A retry uses the category the run
was started with.

**Resume.** After a crash or restart, `POST /api/v1/crawls/{id}/resume` continues from the
database state. Items already `REGISTERED` or `DONE` are not touched.

**Cancel.** `POST /api/v1/crawls/{id}/cancel` stops after the in-flight items finish.
A cancelled run never marks anything as missing.

**Security.**
- Service-to-service authentication with an API key sent to ESDI.
- `DATA_DIR` mounted read-only into the Crawler container.
- Root allow-list, path normalisation and no symlink escape.

**Observability.** Structured logs with a crawl id, Micrometer counters
(`discovered`, `registered`, `classified`, `needs_classification`, `failed`, `skipped`,
`changed`, `missing`), and the progress endpoint above.

---

## 9. Operational runbook

### First import

1. Make sure ESDI, Convertor, RabbitMQ and their databases are running.
2. **Tell users that no uploads are allowed until the import is finished.**
3. Start the Crawler with `DATA_DIR` pointing at the shared folder.
4. Decide the category for this run. If the new datasets share one category (and location
   division), pass them. If they are mixed, or you do not know, leave them out.
5. Run a **dry run** and check the counts, the list of formats found, and how many datasets
   would be classified versus `NEEDS_CLASSIFICATION`.
6. Start the real crawl and watch `GET /api/v1/crawls/{id}`.
7. When the crawl is `COMPLETED`, check Convertor jobs are finished (queue empty).
8. Retry failed items if any. Ask an admin to classify everything in `NEEDS_CLASSIFICATION`.
9. Re-open uploads in ESDI.

### Later re-runs (new or removed datasets)

1. Start the Crawler (it can stay stopped between runs).
2. Choose the category for the datasets that were added since the last run, or leave it empty.
3. Run a dry run to see new / changed / missing counts.
4. Start the real run. New datasets are registered and converted, missing ones are marked.
5. Review any `CHANGED` items in the run summary, and have an admin classify any new
   `NEEDS_CLASSIFICATION` datasets.
6. If the run aborted because too many datasets looked missing, check the volume mount first.

---

## 10. Configuration

| Variable | Meaning | Default |
|---|---|---|
| `DATA_DIR` | shared data folder (contains `datasets/`) | required |
| `DATASET_EXTENSIONS` | file extensions treated as datasets | tif, tiff, zip, shp, gpkg, geojson, jp2 |
| `ESDI_BASE_URL` | ESDI address | required |
| `ESDI_API_KEY` | service key for the internal ESDI endpoints | required |
| `CRAWLER_DB_URL` | crawler database | from compose |
| `WORKERS` | parallel registrations | 3 |
| `STABLE_SECONDS` | skip datasets modified more recently than this | 60 |
| `MAX_QUEUE_DEPTH` | pause when the Convertor queue is deeper than this | 200 |
| `MAX_MISSING_PERCENT` | abort marking missing above this share of known datasets | 20 |
| `RABBITMQ_MGMT_URL` | read-only queue depth check | required |
| `SERVER_PORT` | crawler HTTP port | 8083 |

Everything comes up with `docker compose up --build` (crawler, its database, Flyway).

---

## 11. Roadmap

| Phase | Work | Done when |
|---|---|---|
| 0. Decisions | Confirm the register endpoint contract. Check that ESDI treats `file_path` as an opaque relative path (download, delete and URL code). List the real formats in `datasets`. Decide how ESDI stores a dataset without category (nullable columns or a placeholder category). Decide whether previews stay visible for removed data | contract and format list agreed |
| 1. ESDI side | Idempotent `register` endpoint with optional category and location, and a unique index on `file_path`. Classification state and its Flyway migration. Hide `NEEDS_CLASSIFICATION` from regular users. Admin filter and bulk classify. Availability fields. File-exists check with 410 `DATASET_FILE_REMOVED` and 503 for unreachable storage. `mark-missing` / restore endpoint. Lookup endpoints for validation. API key auth | registering the same path twice gives one resource, a dataset without category is saved as `NEEDS_CLASSIFICATION` and hidden, and downloading a deleted file gives a clear 410 |
| 2. Skeleton | Spring Boot project (Java 21), own DB and Flyway, compose, `crawl_run` and `crawl_item` tables | `docker compose up` starts clean |
| 3. Scanner | Walker, dataset detector (files, grouped shapefiles, `.gdb` folders, zips), fingerprints, stable-file check, dry-run | unit tests on a fixture folder with mixed formats pass |
| 4. Pipeline | Worker pool, ESDI client, status transitions, fingerprint skipping, per-run category and location with validation against ESDI | a small folder imports end to end, with and without a category |
| 5. Re-run support | Comparison with known state, `CHANGED` reporting, `MISSING` detection with safeguards, restore of returned files | adding and deleting files between runs gives the right results, and old datasets are never reclassified |
| 6. Backpressure and recovery | Queue-depth throttling, retries, circuit breaker, resume, cancel, retry-failed | kill and restart mid-run continues correctly |
| 7. Convertor check | Make sure the detector covers the loose formats found in phase 0. Clean "source not found" failure | every format in the folder is either converted or cleanly `NOT_APPLICABLE` |
| 8. Hardening | Root allow-list, symlink checks, metrics, load test on a large folder, optional `REPROCESS` for changed files, docs | large import runs without overloading ESDI or Convertor |

---

## 12. Out of scope

- Copying, moving or deleting dataset files.
- Generating metadata, COG, previews or thumbnails (ESDI and Convertor do this).
- Watching folders continuously. New datasets are found by re-running the Crawler.
- Guessing categories or location divisions from file names, folders or geometry.
- Reclassifying datasets that are already registered.
- Deleting anything from ESDI when a file disappears. Records are only marked `MISSING`.
