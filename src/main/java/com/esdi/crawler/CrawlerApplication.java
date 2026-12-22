package com.esdi.crawler;

import com.esdi.crawler.config.CrawlerProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(CrawlerProperties.class)
public class CrawlerApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                CrawlerApplication.class,
                args);
    }
}