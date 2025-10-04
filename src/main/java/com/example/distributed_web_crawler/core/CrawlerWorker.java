package com.example.distributed_web_crawler.core;


import com.example.distributed_web_crawler.service.CrawlerMetricsService;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.util.concurrent.TimeUnit;

@Slf4j
public class CrawlerWorker implements Runnable{
    private final URLQueueManager queueManager;
    private final URLDeduplicator deduplicator;
    private final RateLimiter rateLimiter;
    private final PageFetcher fetcher;
    private final CrawlResultProcessor processor;
    private final CrawlerMetricsService metricsService;
    private final int maxDepth;
    private volatile boolean running;

    public CrawlerWorker(URLQueueManager queueManager,
                         URLDeduplicator deduplicator,
                         RateLimiter rateLimiter,
                         CrawlResultProcessor processor,
                         CrawlerMetricsService metricsService,
                         int maxDepth) {
        this.queueManager = queueManager;
        this.deduplicator = deduplicator;
        this.rateLimiter = rateLimiter;
        this.fetcher = new PageFetcher();
        this.processor = processor;
        this.metricsService = metricsService;
        this.maxDepth = maxDepth;
        this.running = true;
    }

    @Override
    public void run(){
        log.info("Worker started: {}",Thread.currentThread().getName());
        while (running){
            try{
                String url = queueManager.getNextURL();
                if(url == null){
                    TimeUnit.SECONDS.sleep(1);
                    continue;
                }
                String domain = extractDomain(url);

                while(!rateLimiter.allowRequest(domain)){
                    TimeUnit.MILLISECONDS.sleep(100);
                }
                long startTime = System.currentTimeMillis();
                CrawlResult result = fetcher.fetch(url);
                long fetchTime = System.currentTimeMillis() - startTime;

                queueManager.markVisited(url);

                if(result.isSuccess()){
                    processor.process(result);
                    metricsService.recordPageProcessed();
                    metricsService.recordFetchTime(fetchTime);

                    int linksAdded =0;
                    if(result.getLinks() != null){
                        for(String link : result.getLinks()){
                            if(isValidURL(link) && !deduplicator.mightContain(link)){
                                queueManager.addURL(link);
                                deduplicator.add(link);
                                linksAdded++;
                            }
                        }
                    }
                    metricsService.recordLinksExtracted(linksAdded);
                    log.debug("Crawled: {} | Links: {}", url, linksAdded);
                }
                else{
                    metricsService.recordPageFailed();
                    log.warn("Failed to crawl: {} | Error: {}", url, result.getErrorMessage());
                }
            }catch (Exception e){

            }
        }
        log.info("Worker stopped: {}", Thread.currentThread().getName());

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
