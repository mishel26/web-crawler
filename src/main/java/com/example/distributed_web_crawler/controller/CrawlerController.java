package com.example.distributed_web_crawler.controller;


import com.example.distributed_web_crawler.service.CrawlerService;
import com.example.distributed_web_crawler.service.CrawlerStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/crawler")
@RequiredArgsConstructor
public class CrawlerController {

    @Data
    @AllArgsConstructor
    public static class ApiResponse {
        private String message;
        private boolean success;
    }

    private final CrawlerService crawlerService;

    @PostMapping("/start")
    public ResponseEntity<ApiResponse> startCrawler( @RequestBody CrawlRequest request) {
        log.info("Received start request with {} URLs", request.getSeedUrls().size());
        crawlerService.startCrawling(request.getSeedUrls());
        return ResponseEntity.ok(new ApiResponse("Crawler started successfully", true));
    }

    @PostMapping("/stop")
    public ResponseEntity<ApiResponse> stopCrawler() {
        log.info("Received stop request");
        crawlerService.stopCrawling();
        return ResponseEntity.ok(new ApiResponse("Crawler stopped successfully", true));
    }

    @GetMapping("/status")
    public ResponseEntity<CrawlerStatus> getStatus() {
        return ResponseEntity.ok(crawlerService.getStatus());
    }

    @GetMapping("/health")
    public ResponseEntity<ApiResponse> health() {
        return ResponseEntity.ok(new ApiResponse("Crawler service is healthy", true));
    }
    @Data
    public static class CrawlRequest {
        //@NotEmpty(message = "Seed URLs cannot be empty")
        private List<String> seedUrls;
    }

}
