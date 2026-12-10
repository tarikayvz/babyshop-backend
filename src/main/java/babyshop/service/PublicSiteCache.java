package babyshop.service;

import java.time.Duration;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.type.TypeReference;

@Service
public class PublicSiteCache {
    private static final Logger logger = LoggerFactory.getLogger(PublicSiteCache.class);
    private static final String PREFIX = "babyshop:site:v1:";
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public PublicSiteCache(StringRedisTemplate redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    public <T> T get(String name, TypeReference<T> type, Supplier<T> loader) {
        String key = PREFIX + name;
        try {
            String json = redis.opsForValue().get(key);
            if (json != null) return mapper.readValue(json, type);
        } catch (RuntimeException exception) {
            logger.debug("Cache read failed: {}", name);
        }
        T value = loader.get();
        if (value == null) return null;
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(value), resolveTtl(name));
        } catch (RuntimeException exception) {
            logger.debug("Cache write failed: {}", name);
        }
        return value;
    }

    public void evict(String name) {
        try {
            redis.delete(PREFIX + name);
        } catch (RuntimeException exception) {
            logger.warn("Cache eviction failed: {}", name);
        }
    }

    public void evictMultiple(String... names) {
        for (String name : names) evict(name);
    }

    public void evictAfterCommit(String... names) {
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evictMultiple(names);
                }
            });
        } else {
            evictMultiple(names);
        }
    }

    private Duration resolveTtl(String name) {
        return switch (name) {
            case "banners", "campaign-band" -> Duration.ofSeconds(15);
            case "categories", "faqs", "socialLinks", "pages" -> Duration.ofSeconds(60);
            default -> Duration.ofSeconds(30);
        };
    }
}
