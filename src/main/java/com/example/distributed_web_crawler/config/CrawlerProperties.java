package com.example.distributed_web_crawler.config;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Controller;

@Data
@Configuration
@ConfigurationProperties(prefix = "crawler")
public class CrawlerProperties {
    private int numWorkers = 10;
    private int requestsPerSecond = 5;
    private int maxDepth = 3;
    private int timeOut = 10000;
    private long bloomFilterSize = 1_000_000;
    private String userAgent = "DistributedCrawler/1.0";
}
