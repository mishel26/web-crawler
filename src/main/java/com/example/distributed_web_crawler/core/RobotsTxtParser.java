package com.example.distributed_web_crawler.core;


import crawlercommons.robots.BaseRobotRules;
import crawlercommons.robots.SimpleRobotRulesParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class RobotsTxtParser {
    private final SimpleRobotRulesParser parser;

    private final Map<String, BaseRobotRules> rulesCache;

    private static final String USER_AGENT = "DistributedCrawler/1.0";

    public RobotsTxtParser(){
        this.parser = new SimpleRobotRulesParser();
        this.rulesCache = new ConcurrentHashMap<>();
    }

    public boolean isAllowed(String url){
        try{
            URI uri = new URI(url);
            String domain = uri.getHost();
            String robotsUrl = uri.getScheme()+"://"+domain + "/robots.txt";

            BaseRobotRules rules = rulesCache.computeIfAbsent(domain,k->fetchRobotRules(robotsUrl));

            boolean allowed = rules.isAllowed(url);
            if(!allowed){
                log.debug("URL blocked by robots.txt: {}",url);

            }
            return allowed;
        } catch (Exception e){
            log.warn("Error checking robots.txt for {}: {}",url,e.getMessage());
            return true;
        }
    }

    public long getCrawlDelay(String url){
        try{
            URI uri = new URI(url);
            String domain = uri.getHost();
            String robotsUrl = uri.getScheme()+"://"+domain+"/robots.txt";

            BaseRobotRules rules = rulesCache.computeIfAbsent(
                    domain, k->fetchRobotRules(robotsUrl)
            );
            return rules.getCrawlDelay();

        } catch (Exception e){
            log.warn("Error getting crawl delay for {}: {}",url,e.getMessage());
            return 0;
        }
    }

    private BaseRobotRules fetchRobotRules(String robotsUrl){
        try{
            URL url = new URL(robotsUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent",USER_AGENT);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);

            int responseCode = connection.getResponseCode();

            if(responseCode == 200){
                byte [] content = connection.getInputStream().readAllBytes();
                log.info("Fetched robots.txt from: {}",robotsUrl);
                return parser.parseContent(
                        robotsUrl,
                        content,
                        "text/plain",
                        USER_AGENT
                );
            } else{
                log.debug("No robots.txt found at: {} (HTTP {})", robotsUrl, responseCode);
                return parser.failedFetch(responseCode);
            }

        } catch (Exception e){
            log.debug("Failed to fetch robots.txt from {}: {}", robotsUrl, e.getMessage());
            return parser.failedFetch(404);

        }
    }

    public void clearCache() {
        rulesCache.clear();
        log.info("Robots.txt cache cleared");
    }
}
