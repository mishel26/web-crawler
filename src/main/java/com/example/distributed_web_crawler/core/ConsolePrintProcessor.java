package com.example.distributed_web_crawler.core;


import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ConsolePrintProcessor implements CrawlResultProcessor{

    @Override
    public void process(CrawlResult result){
        log.info("Crawled {}, title {}, links {}",result.getUrl(),result.getTitle(),(result.getLinks() != null ? result.getLinks().size():0));
    }
}
