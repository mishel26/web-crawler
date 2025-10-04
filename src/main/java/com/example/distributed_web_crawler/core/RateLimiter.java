package com.example.distributed_web_crawler.core;

import java.util.concurrent.ConcurrentHashMap;

public class RateLimiter {
    private final ConcurrentHashMap<String,TokenBucket>buckets;

    private final int requestsPerSecond;

    public RateLimiter(int requestsPerSecond) {
        this.buckets = new ConcurrentHashMap<>();
        this.requestsPerSecond = requestsPerSecond;
    }

    public boolean allowRequest(String domain) {
        TokenBucket bucket = buckets.computeIfAbsent(
                domain,
                k -> new TokenBucket(requestsPerSecond)
        );
        return bucket.tryConsume();
    }

    private static class TokenBucket {
        private final int capacity;
        private final long refillIntervalMs;
        private long lastRefillTime;
        private int tokens;

        public TokenBucket(int requestsPerSecond) {
            this.capacity = requestsPerSecond;
            this.refillIntervalMs = 1000 / requestsPerSecond;
            this.tokens = capacity;
            this.lastRefillTime = System.currentTimeMillis();
        }

        public synchronized boolean tryConsume() {
            refill();
            if (tokens > 0) {
                tokens--;
                return true;
            }
            return false;
        }

        private void refill() {
            long now = System.currentTimeMillis();
            long timePassed = now - lastRefillTime;
            int tokensToAdd = (int) (timePassed / refillIntervalMs);

            if (tokensToAdd > 0) {
                tokens = Math.min(capacity, tokens + tokensToAdd);
                lastRefillTime = now;
            }
        }
    }
}
