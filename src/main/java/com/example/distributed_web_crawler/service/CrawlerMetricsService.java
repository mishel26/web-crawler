package com.example.distributed_web_crawler.service;


import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class CrawlerMetricsService {
    private final Counter pagesProcessed;
    private final Counter pagesFailed;
    private final Counter linksExtracted;
    private final Timer fetchTimer;

    public CrawlerMetricsService(MeterRegistry registry) {
        this.pagesProcessed = Counter.builder("crawler.pages.processed")
                .description("Total pages successfully processed")
                .register(registry);

        this.pagesFailed = Counter.builder("crawler.pages.failed")
                .description("Total pages failed to process")
                .register(registry);

        this.linksExtracted = Counter.builder("crawler.links.extracted")
                .description("Total links extracted")
                .register(registry);

        this.fetchTimer = Timer.builder("crawler.fetch.duration")
                .description("Time taken to fetch pages")
                .register(registry);
    }
    public void recordPageProcessed() {
        pagesProcessed.increment();
    }

    public void recordPageFailed() {
        pagesFailed.increment();
    }

    public void recordLinksExtracted(int count) {
        linksExtracted.increment(count);
    }

    public void recordFetchTime(long milliseconds) {
        fetchTimer.record(milliseconds, TimeUnit.MILLISECONDS);
    }
}
