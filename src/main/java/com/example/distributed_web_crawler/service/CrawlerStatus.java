package com.example.distributed_web_crawler.service;


import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CrawlerStatus {
    private boolean running;
    private long queueSize;
    private long visitedCount;
    private int numWorkers;
}
