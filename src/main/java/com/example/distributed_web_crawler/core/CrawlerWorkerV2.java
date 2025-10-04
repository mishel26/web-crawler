package com.example.distributed_web_crawler.core;

import com.example.distributed_web_crawler.kafka.CrawlEvent;
import com.example.distributed_web_crawler.kafka.CrawlEventProducer;
import com.example.distributed_web_crawler.service.CrawlerMetricsService;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
public class CrawlerWorkerV2 implements Runnable{
    private final URLQueueManager queueManager;
    private final URLDeduplicator deduplicator;
    private final RateLimiter rateLimiter;
    private final RobotsTxtParser robotsParser;
    private final PageFetcher fetcher;
    private final CrawlResultProcessor processor;
    private final CrawlerMetricsService metricsService;
    private final CrawlEventProducer eventProducer;
    private final int maxDepth;
    private volatile boolean running;

    public CrawlerWorkerV2(URLQueueManager queueManager,
                           URLDeduplicator deduplicator,
                           RateLimiter rateLimiter,
                           RobotsTxtParser robotsParser,
                           CrawlResultProcessor processor,
                           CrawlerMetricsService metricsService,
                           CrawlEventProducer eventProducer,
                           int maxDepth) {
        this.queueManager = queueManager;
        this.deduplicator = deduplicator;
        this.rateLimiter = rateLimiter;
        this.robotsParser = robotsParser;
        this.fetcher = new PageFetcher();
        this.processor = processor;
        this.metricsService = metricsService;
        this.eventProducer = eventProducer;
        this.maxDepth = maxDepth;
        this.running = true;



    }

    @Override
    public void run() {
        log.info("Worker started: {}", Thread.currentThread().getName());

        while (running) {
            try {
                String url = queueManager.getNextURL();

                if (url == null) {
                    TimeUnit.SECONDS.sleep(1);
                    continue;
                }

                // Check robots.txt
                if (!robotsParser.isAllowed(url)) {
                    queueManager.markVisited(url);
                    publishFailedEvent(url, "Blocked by robots.txt");
                    log.debug("Skipped (robots.txt): {}", url);
                    continue;
                }

                String domain = extractDomain(url);

                // Apply crawl delay from robots.txt
                long crawlDelay = robotsParser.getCrawlDelay(url);
                if (crawlDelay > 0) {
                    TimeUnit.MILLISECONDS.sleep(crawlDelay);
                }

                // Wait for rate limit
                while (!rateLimiter.allowRequest(domain)) {
                    TimeUnit.MILLISECONDS.sleep(100);
                }

                // Publish START event
                publishStartEvent(url);

                // Fetch and process
                long startTime = System.currentTimeMillis();
                CrawlResult result = fetcher.fetch(url);
                long fetchTime = System.currentTimeMillis() - startTime;

                queueManager.markVisited(url);

                if (result.isSuccess()) {
                    processor.process(result);
                    metricsService.recordPageProcessed();
                    metricsService.recordFetchTime(fetchTime);

                    // Add new links
                    int linksAdded = 0;
                    if (result.getLinks() != null) {
                        for (String link : result.getLinks()) {
                            if (isValidURL(link) &&
                                    !deduplicator.mightContain(link) &&
                                    robotsParser.isAllowed(link)) {
                                queueManager.addURL(link);
                                deduplicator.add(link);
                                linksAdded++;
                            }
                        }
                    }
                    metricsService.recordLinksExtracted(linksAdded);

                    // Publish SUCCESS event
                    publishSuccessEvent(url, result.getTitle(), linksAdded, fetchTime);

                    log.debug("Crawled: {} | Links: {} | Time: {}ms", url, linksAdded, fetchTime);
                } else {
                    metricsService.recordPageFailed();
                    publishFailedEvent(url, result.getErrorMessage());
                    log.warn("Failed to crawl: {} | Error: {}", url, result.getErrorMessage());
                }

            } catch (Exception e) {
                log.error("Worker error: {}", e.getMessage(), e);
            }
        }

        log.info("Worker stopped: {}", Thread.currentThread().getName());
    }

    private void publishStartEvent(String url) {
        CrawlEvent event = CrawlEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("STARTED")
                .url(url)
                .timestamp(System.currentTimeMillis())
                .build();
        eventProducer.publishCrawlEvent(event);
    }

    private void publishSuccessEvent(String url, String title, int linksFound, long fetchTime) {
        CrawlEvent event = CrawlEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("COMPLETED")
                .url(url)
                .title(title)
                .linksFound(linksFound)
                .fetchTimeMs(fetchTime)
                .timestamp(System.currentTimeMillis())
                .build();
        eventProducer.publishCrawlEvent(event);
    }

    private void publishFailedEvent(String url, String errorMessage) {
        CrawlEvent event = CrawlEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("FAILED")
                .url(url)
                .errorMessage(errorMessage)
                .timestamp(System.currentTimeMillis())
                .build();
        eventProducer.publishCrawlEvent(event);
    }

    public void stop() {
        running = false;
    }

    private String extractDomain(String url) {
        try {
            return new URI(url).getHost();
        } catch (Exception e) {
            return "unknown";
        }
    }



    private boolean isValidURL(String url) {
        return url != null &&
                (url.startsWith("http://") || url.startsWith("https://")) &&
                !url.contains("#") &&
                !url.endsWith(".pdf") &&
                !url.endsWith(".jpg") &&
                !url.endsWith(".png");
    }
}
