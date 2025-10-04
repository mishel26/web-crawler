package com.example.distributed_web_crawler.core;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

public class URLQueueManager {
    private final JedisPool jedisPool;
    private static final String QUEUE_KEY = "crawler:queue";
    private static final String VISITED_KEY = "crawler:visited";
    private static final String IN_PROGRESS_KEY = "crawler:in_progress";


    public URLQueueManager(JedisPool jedisPool){
        this.jedisPool = jedisPool;
    }

    public void addURL(String url){
        try(Jedis jedis = jedisPool.getResource()){
         if(!isVisited(url) && !isInProgress(url)){
             jedis.lpush(QUEUE_KEY,url);
         }
        }
    }

    public String getNextURL(){
        try(Jedis jedis = jedisPool.getResource()){
            String url = jedis.rpop(QUEUE_KEY);
            if(null != url){
                jedis.sadd(IN_PROGRESS_KEY,url);
            }
            return url;
        }
    }

    public void markVisited(String url){
        try(Jedis jedis = jedisPool.getResource()){
            jedis.sadd(VISITED_KEY,url);
            jedis.srem(IN_PROGRESS_KEY,url);
        }
    }

    public boolean isVisited(String url){
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.sismember(VISITED_KEY, url);
        }
    }

    public boolean isInProgress(String url) {
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.sismember(IN_PROGRESS_KEY, url);
        }
    }
    public long getQueueSize(){
        try(Jedis jedis = jedisPool.getResource()){
            return jedis.llen(QUEUE_KEY);
        }
    }

    public long getVisitedCount(){
        try(Jedis jedis = jedisPool.getResource()){
            return jedis.scard(VISITED_KEY);
        }
    }
}
