package com.example.distributed_web_crawler.kafka;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrawlEvent {
    private String eventId;
    private String eventType;
    private String url;
    private String title;
    private int linksFound;
    private long fetchTimeMs;
    private long timestamp;
    private String errorMessage;
}
