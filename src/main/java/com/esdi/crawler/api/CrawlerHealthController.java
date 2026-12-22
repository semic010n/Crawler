package com.esdi.crawler.api;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.esdi.crawler.config.CrawlerProperties;

@RestController
@RequestMapping("/api/v1")
public class CrawlerHealthController {

    private final CrawlerProperties properties;

    public CrawlerHealthController(
            CrawlerProperties properties) {

        this.properties = properties;
    }

    @GetMapping("/crawler-info")
    public Map<String, Object> info() {
        Path datasetsDirectory = properties.dataDir()
                .resolve("datasets")
                .normalize();

        return Map.of(
                "dataDir", properties.dataDir().toString(),
                "datasetsDirectory", datasetsDirectory.toString(),
                "datasetsDirectoryReadable",
                Files.isReadable(datasetsDirectory),
                "workers", properties.workers(),
                "stableSeconds", properties.stableSeconds());
    }
}