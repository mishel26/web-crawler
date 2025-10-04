package com.example.distributed_web_crawler.kafka;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CrawlEventProducer {
    private final KafkaTemplate<String, CrawlEvent> crawlEventKafkaTemplate;
    private final KafkaTemplate<String, CrawlMetricsEvent> metricsEventKafkaTemplate;

    private static final String CRAWL_EVENTS_TOPIC = "crawler.events";
    private static final String METRICS_EVENTS_TOPIC = "crawler.metrics";


    public void publishCrawlEvent(CrawlEvent event){
        try{
            crawlEventKafkaTemplate.send(CRAWL_EVENTS_TOPIC, event.getUrl(), event);
            log.debug("Published crawl event: {} - {}", event.getEventType(), event.getUrl());
        } catch (Exception e){
            log.error("Failed to publish crawl event: {}",e.getMessage());
        }
    }

    public void publishMetricsEvent(CrawlMetricsEvent event) {
        try {
            metricsEventKafkaTemplate.send(METRICS_EVENTS_TOPIC, event.getEventId(), event);
            log.debug("Published metrics event: queueSize={}, visited={}",
                    event.getQueueSize(), event.getVisitedCount());
        } catch (Exception e) {
            log.error("Failed to publish metrics event: {}", e.getMessage(), e);
        }
    }



}
