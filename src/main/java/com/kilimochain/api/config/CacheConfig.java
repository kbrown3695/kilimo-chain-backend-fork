package com.kilimochain.api.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig {
    // Redis cache configuration is handled by Spring Boot auto-configuration
    // with properties in application.properties:
    // spring.cache.type=redis
    // spring.redis.host=localhost
    // spring.redis.port=6379
    // spring.cache.redis.time-to-live=1800000 (30 minutes)
}
