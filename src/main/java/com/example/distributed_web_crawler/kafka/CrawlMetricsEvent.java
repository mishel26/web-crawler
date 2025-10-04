package com.example.distributed_web_crawler.kafka;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.checkerframework.checker.units.qual.N;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CrawlMetricsEvent {
    private String eventId;
    private long queueSize;
    private long visitedCount;
    private long pagesProcessed;
    private long pagesFailed;
    private int activeWorkers;
    private long timestamp;

}
