package com.example.distributed_web_crawler.core;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;

public class PageFetcher {
    private static final int TIMEOUT = 10000;
    private static final String USER_AGENT = "DistributedCrawler/1.0";
    public CrawlResult fetch(String url){
        try{
            Document doc = Jsoup.connect(url)
                    .userAgent(USER_AGENT)
                    .timeout(TIMEOUT)
                    .followRedirects(true)
                    .get();
            return new CrawlResult(url,doc.title(),doc.text(),doc.select("a[href]").eachAttr("abs:href"),true,null);
        }catch (IOException e){
            return new CrawlResult(url,null,null,null,false,e.getMessage());
        }
    }
}
