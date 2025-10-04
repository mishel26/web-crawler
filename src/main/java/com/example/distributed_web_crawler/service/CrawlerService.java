package com.example.distributed_web_crawler.service;


import com.example.distributed_web_crawler.config.CrawlerProperties;
import com.example.distributed_web_crawler.core.*;
import com.example.distributed_web_crawler.kafka.CrawlEventProducer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.PostMapping;
import redis.clients.jedis.JedisPool;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class CrawlerService {

    private volatile boolean running;
    private final JedisPool jedisPool;
    private final CrawlerProperties properties;
    private final CrawlerMetricsService metricsService;

    private URLQueueManager queueManager;
    private URLDeduplicator deduplicator;
    private RateLimiter rateLimiter;
    private CrawlResultProcessor processor;
    private ExecutorService executorService;
    private List<CrawlerWorkerV2> workers;
    private RobotsTxtParser robotsParser;
    private CrawlEventProducer eventProducer;


    public CrawlerService(JedisPool jedisPool,
                          CrawlerProperties properties,
                          CrawlerMetricsService metricsService,
                          RobotsTxtParser robotsParser,
                          CrawlEventProducer eventProducer){
        this.jedisPool = jedisPool;
        this.properties = properties;
        this.metricsService = metricsService;
        this.workers = new ArrayList<>();
        this.robotsParser = robotsParser;
        this.eventProducer = eventProducer;
    }


    @PostConstruct
    public void init(){
        log.info("Initializing Crawler Service...");
        this.queueManager = new URLQueueManager(jedisPool);
        this.deduplicator = new URLDeduplicator(properties.getBloomFilterSize());
        this.rateLimiter = new RateLimiter(properties.getRequestsPerSecond());
        this.executorService = Executors.newFixedThreadPool(properties.getNumWorkers());
        this.processor = new ConsolePrintProcessor(); // Using console for now

        log.info("Crawler Service initialized successfully");
    }




    public void startCrawling(List<String> seedUrls){
        if(running){
            log.warn("Crawler is already running");
            return;
        }

        log.info("Starting crawler with {} seed URLs",seedUrls.size());
        running = true;

        for(String url : seedUrls){
            queueManager.addURL(url);
            deduplicator.add(url);
        }
        for(int i=0;i<properties.getNumWorkers();i++){
            CrawlerWorkerV2 worker = new CrawlerWorkerV2(
                    queueManager,
                    deduplicator,
                    rateLimiter,
                    robotsParser,
                    processor,
                    metricsService,
                    eventProducer,
                    properties.getMaxDepth()
            );
            workers.add(worker);
            executorService.submit(worker);
        }
        log.info("Crawler started with {} workers",properties.getNumWorkers());
    }
    public void stopCrawling(){
         if(!running){
             log.warn("Crawler is not running");
             return;
         }
         log.info("Stopping crawler...");
         running = false;
         workers.forEach(CrawlerWorkerV2::stop);

         executorService.shutdown();
         try{
             if(!executorService.awaitTermination(30, TimeUnit.SECONDS)){
                 executorService.shutdown();
             }
         } catch (InterruptedException e){
             executorService.shutdownNow();
             Thread.currentThread().interrupt();
         }
         workers.clear();
         log.info("Crawler stopped");
    }

    public CrawlerStatus getStatus(){
        return CrawlerStatus.builder()
                        .running(running)
                                .queueSize(queueManager.getQueueSize())
                                        .visitedCount(queueManager.getVisitedCount())
                                                .numWorkers(properties.getNumWorkers())
                .build();
    }

    @PreDestroy
    public void cleanup(){
        if(running){
            stopCrawling();
        }
        jedisPool.close();
        log.info("Crawler Service cleaned up");
    }
}
