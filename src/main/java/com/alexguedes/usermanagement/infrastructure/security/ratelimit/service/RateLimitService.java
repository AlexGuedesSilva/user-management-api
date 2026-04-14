package com.alexguedes.usermanagement.infrastructure.security.ratelimit.service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alexguedes.usermanagement.infrastructure.config.properties.RateLimitProperties;
import com.alexguedes.usermanagement.infrastructure.security.ratelimit.model.RateLimitType;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.proxy.ProxyManager;

@Service
public class RateLimitService {

    private final ProxyManager<String> proxyManager;
    private final RateLimitProperties rateLimitProperties;
    private final Map<String, Bucket> localBuckets = new ConcurrentHashMap<>();

    public RateLimitService(@Autowired(required = false) ProxyManager<String> proxyManager,
                            RateLimitProperties rateLimitProperties) {
        this.proxyManager = proxyManager;
        this.rateLimitProperties = rateLimitProperties;
    }

    public Bucket resolveBucket(String key, RateLimitType type) {

        if (proxyManager != null) {
            return proxyManager.builder().build(key, () -> bucketConfiguration(type));
        }

        return localBuckets.computeIfAbsent(key, ignored ->
                Bucket.builder()
                        .addLimit(newBandwidth(type))
                        .build()
        );
    }

    public Map<String, Bucket> resolveBuckets(List<String> keys, RateLimitType type) {
        return keys.stream()
                .collect(Collectors.toMap(
                        key -> key,
                        key -> resolveBucket(key, type)
                ));
    }

    private BucketConfiguration bucketConfiguration(RateLimitType type) {
        return BucketConfiguration.builder()
                .addLimit(newBandwidth(type))
                .build();
    }

    private Bandwidth newBandwidth(RateLimitType type) {
        return switch (type) {
            case LOGIN -> Bandwidth.builder()
                    .capacity(rateLimitProperties.getLogin().getCapacity())
                    .refillIntervally(
                            rateLimitProperties.getLogin().getRefillTokens(),
                            rateLimitProperties.getLogin().getRefillDuration()
                    )
                    .build();
        };
    }
}
