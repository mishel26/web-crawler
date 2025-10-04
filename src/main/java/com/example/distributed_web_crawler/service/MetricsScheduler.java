package com.example.distributed_web_crawler.service;


import com.example.distributed_web_crawler.kafka.CrawlEventProducer;
import com.example.distributed_web_crawler.kafka.CrawlMetricsEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class MetricsScheduler {

    private final CrawlerService crawlerService;
    private final CrawlEventProducer eventProducer;

    @Scheduled(fixedRate = 60000) // Every minute
    public void publishMetrics() {
        try {
            CrawlerStatus status = crawlerService.getStatus();

            CrawlMetricsEvent event = CrawlMetricsEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .queueSize(status.getQueueSize())
                    .visitedCount(status.getVisitedCount())
                    .activeWorkers(status.getNumWorkers())
                    .timestamp(System.currentTimeMillis())
                    .build();

            eventProducer.publishMetricsEvent(event);
            log.debug("Published metrics: queue={}, visited={}",
                    status.getQueueSize(), status.getVisitedCount());
        } catch (Exception e) {
            log.error("Failed to publish metrics: {}", e.getMessage());
        }
    }
}
