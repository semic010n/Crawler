package com.esdi.crawler.crawl;

import com.esdi.crawler.config.CrawlerProperties;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.FileVisitor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

@Service
public class DatasetScanner {

    private final CrawlerProperties properties;

    public DatasetScanner(
            CrawlerProperties properties) {

        this.properties = properties;
    }

    /**
     * Walks a folder lazily. Each discovered dataset is sent immediately to
     * the consumer; the complete folder listing is never loaded into memory.
     */
    public void scan(
            String root,
            Consumer<DatasetCandidate> consumer)
            throws IOException {

        Path dataDirectory = properties.dataDir()
                .toAbsolutePath()
                .normalize();

        Path datasetsDirectory = dataDirectory
                .resolve("datasets")
                .toRealPath();

        Path scanRoot = ".".equals(root)
                ? datasetsDirectory
                : datasetsDirectory.resolve(root)
                        .normalize()
                        .toRealPath();

        if (!scanRoot.startsWith(datasetsDirectory)) {
            throw new IllegalArgumentException(
                    "The scan root is outside datasets.");
        }

        Instant stableBefore = Instant.now()
                .minusSeconds(properties.stableSeconds());

        Files.walkFileTree(
                scanRoot,
                new DatasetFileVisitor(
                        dataDirectory,
                        stableBefore,
                        consumer));
    }

    private final class DatasetFileVisitor
            implements FileVisitor<Path> {

        private final Path dataDirectory;
        private final Instant stableBefore;
        private final Consumer<DatasetCandidate> consumer;

        private DatasetFileVisitor(
                Path dataDirectory,
                Instant stableBefore,
                Consumer<DatasetCandidate> consumer) {

            this.dataDirectory = dataDirectory;
            this.stableBefore = stableBefore;
            this.consumer = consumer;
        }

        @Override
        public FileVisitResult preVisitDirectory(
                Path directory,
                BasicFileAttributes attributes)
                throws IOException {

            if (isIgnored(directory)) {
                return FileVisitResult.SKIP_SUBTREE;
            }

            if (isFileGeodatabase(directory)) {
                consumer.accept(summarizeDirectory(
                        directory,
                        DatasetKind.FILE_GEODATABASE));

                return FileVisitResult.SKIP_SUBTREE;
            }

            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFile(
                Path file,
                BasicFileAttributes attributes)
                throws IOException {

            if (isIgnored(file)) {
                return FileVisitResult.CONTINUE;
            }

            String extension = extensionOf(file);

            if ("shp".equals(extension)) {
                consumer.accept(summarizeShapefile(file));
                return FileVisitResult.CONTINUE;
            }

            if (!properties.datasetExtensions()
                    .contains(extension)) {

                return FileVisitResult.CONTINUE;
            }

            consumer.accept(summarizeSingleFile(file));

            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFileFailed(
                Path file,
                IOException exception) {

            // Later, inaccessible files will become FAILED crawl items.
            // For now, continue scanning the remaining files.
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult postVisitDirectory(
                Path directory,
                IOException exception) {

            return FileVisitResult.CONTINUE;
        }

        private DatasetCandidate summarizeSingleFile(
                Path file)
                throws IOException {

            long size = Files.size(file);
            Instant modifiedAt = Files.getLastModifiedTime(file)
                    .toInstant();

            return candidate(
                    file,
                    DatasetKind.SINGLE_FILE,
                    size,
                    modifiedAt);
        }

        private DatasetCandidate summarizeShapefile(
                Path shapefile)
                throws IOException {

            Path parent = shapefile.getParent();

            String fileName = shapefile.getFileName()
                    .toString();

            String baseName = fileName.substring(
                    0,
                    fileName.length() - 4);

            long totalSize = 0;
            Instant latestModifiedAt = Instant.EPOCH;

            try (Stream<Path> siblings = Files.list(parent)) {
                for (Path sibling : siblings.toList()) {
                    if (!Files.isRegularFile(sibling)) {
                        continue;
                    }

                    String siblingName = sibling.getFileName()
                            .toString();

                    if (!siblingName.startsWith(baseName + ".")) {
                        continue;
                    }

                    totalSize += Files.size(sibling);

                    Instant modifiedAt =
                            Files.getLastModifiedTime(sibling)
                                    .toInstant();

                    if (modifiedAt.isAfter(latestModifiedAt)) {
                        latestModifiedAt = modifiedAt;
                    }
                }
            }

            return candidate(
                    shapefile,
                    DatasetKind.SHAPEFILE,
                    totalSize,
                    latestModifiedAt);
        }

        private DatasetCandidate summarizeDirectory(
                Path directory,
                DatasetKind datasetKind)
                throws IOException {

            DirectoryStatistics statistics =
                    new DirectoryStatistics();

            Files.walkFileTree(
                    directory,
                    new FileVisitor<>() {

                        @Override
                        public FileVisitResult preVisitDirectory(
                                Path current,
                                BasicFileAttributes attributes) {

                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFile(
                                Path file,
                                BasicFileAttributes attributes) {

                            statistics.totalSizeBytes +=
                                    attributes.size();

                            Instant modifiedAt =
                                    attributes.lastModifiedTime()
                                            .toInstant();

                            if (modifiedAt.isAfter(
                                    statistics.latestModifiedAt)) {

                                statistics.latestModifiedAt =
                                        modifiedAt;
                            }

                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFileFailed(
                                Path file,
                                IOException exception) {

                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult postVisitDirectory(
                                Path current,
                                IOException exception) {

                            return FileVisitResult.CONTINUE;
                        }
                    });

            return candidate(
                    directory,
                    datasetKind,
                    statistics.totalSizeBytes,
                    statistics.latestModifiedAt);
        }

        private DatasetCandidate candidate(
                Path path,
                DatasetKind datasetKind,
                long totalSizeBytes,
                Instant latestModifiedAt) {

            String relativePath = dataDirectory
                    .relativize(path.toAbsolutePath().normalize())
                    .toString()
                    .replace('\\', '/');

            String fingerprint = relativePath
                    + "|"
                    + totalSizeBytes
                    + "|"
                    + latestModifiedAt.toEpochMilli();

            boolean stable = !latestModifiedAt.isAfter(
                    stableBefore);

            return new DatasetCandidate(
                    relativePath,
                    datasetKind,
                    fingerprint,
                    totalSizeBytes,
                    latestModifiedAt,
                    stable);
        }

        private boolean isFileGeodatabase(Path directory) {
            Path name = directory.getFileName();

            return name != null
                    && name.toString()
                            .toLowerCase(Locale.ROOT)
                            .endsWith(".gdb");
        }

        private boolean isIgnored(Path path) {
            Path name = path.getFileName();

            if (name == null) {
                return false;
            }

            String text = name.toString();

            return text.startsWith(".")
                    || text.equalsIgnoreCase(".gitkeep")
                    || text.endsWith("~")
                    || text.endsWith(".tmp")
                    || text.endsWith(".part");
        }

        private String extensionOf(Path file) {
            String name = file.getFileName()
                    .toString()
                    .toLowerCase(Locale.ROOT);

            int dot = name.lastIndexOf('.');

            return dot < 0
                    ? ""
                    : name.substring(dot + 1);
        }
    }

    private static final class DirectoryStatistics {
        private long totalSizeBytes;
        private Instant latestModifiedAt = Instant.EPOCH;
    }
}