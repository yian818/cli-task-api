package com.trae.cli.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class RequestCacheService {

    private final Map<String, Long> requestCache = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public RequestCacheService() {
        scheduler.scheduleAtFixedRate(this::cleanExpiredEntries, 60, 60, TimeUnit.SECONDS);
    }

    public boolean isDuplicateRequest(String key, long intervalMs) {
        Long lastTime = requestCache.get(key);
        long currentTime = System.currentTimeMillis();

        if (lastTime != null && (currentTime - lastTime) < intervalMs) {
            log.warn("检测到重复请求: key={}, 间隔={}ms", key, currentTime - lastTime);
            return true;
        }

        requestCache.put(key, currentTime);
        return false;
    }

    public void removeRequest(String key) {
        requestCache.remove(key);
    }

    public void clearAll() {
        requestCache.clear();
        log.info("已清空请求缓存");
    }

    public int getCacheSize() {
        return requestCache.size();
    }

    private void cleanExpiredEntries() {
        long now = System.currentTimeMillis();
        long maxAge = 5 * 60 * 1000;

        int beforeSize = requestCache.size();
        requestCache.entrySet().removeIf(entry -> (now - entry.getValue()) > maxAge);
        int removed = beforeSize - requestCache.size();

        if (removed > 0) {
            log.debug("清理过期请求缓存: 移除{}个条目", removed);
        }
    }
}
