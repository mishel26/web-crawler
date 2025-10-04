package com.example.distributed_web_crawler.core;


import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class CrawlResult {
    private String url;
    private String title;
    private String content;
    private List<String> links;
    private boolean success;
    private String errorMessage;
}
