package com.example.distributed_web_crawler.core;

import com.google.common.hash.BloomFilter;
import com.google.common.hash.Funnels;

import java.nio.charset.Charset;

public class URLDeduplicator {
    private final BloomFilter<String>bloomFilter;

    public URLDeduplicator(long expectedInsertions){
        this.bloomFilter = BloomFilter.create(Funnels.stringFunnel(Charset.defaultCharset()),
                expectedInsertions,0.01);

    }
    public boolean mightContain(String url){
        return bloomFilter.mightContain(url);
    }

    public void add(String url){
        bloomFilter.put(url);
    }
}
