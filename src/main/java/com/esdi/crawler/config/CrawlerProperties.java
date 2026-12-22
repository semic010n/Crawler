package com.esdi.crawler.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.nio.file.Path;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.crawler")
public record CrawlerProperties(

        @NotNull
        Path dataDir,

        @Min(1)
        @Max(20)
        int workers,

        @Min(0)
        @Max(3600)
        long stableSeconds,

        @Min(0)
        @Max(100)
        int maxMissingPercent,

        @NotNull
        List<String> datasetExtensions,

        @Valid
        @NotNull
        Esdi esdi) {

    public record Esdi(
            @NotBlank String baseUrl,
            @NotBlank String apiKey) {
    }
}