package com.chatbot.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.Refill;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;

@Configuration
public class RateLimitConfig {

    @Value("${spring.data.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    @Value("${spring.data.redis.password:}")
    private String redisPassword;

    private LettuceBasedProxyManager<String> proxyManager;
    private RedisClient redisClient;
    private StatefulRedisConnection<String, byte[]> redisConnection;

    @PostConstruct
    public void init() {
        RedisURI.Builder uriBuilder = RedisURI.builder()
                .withHost(redisHost)
                .withPort(redisPort);
        
        if (redisPassword != null && !redisPassword.isEmpty() && !redisPassword.equals("changeme")) {
            uriBuilder.withPassword(redisPassword.toCharArray());
        } else if (redisPassword != null && redisPassword.equals("changeme")) {
             uriBuilder.withPassword("changeme".toCharArray());
        }

        redisClient = RedisClient.create(uriBuilder.build());
        
        redisConnection = redisClient.connect(RedisCodec.of(StringCodec.UTF8, ByteArrayCodec.INSTANCE));
        
        proxyManager = LettuceBasedProxyManager.builderFor(redisConnection)
                .withExpirationStrategy(io.github.bucket4j.distributed.ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(Duration.ofSeconds(60)))
                .build();
    }

    @PreDestroy
    public void cleanup() {
        if (redisConnection != null) redisConnection.close();
        if (redisClient != null) redisClient.shutdown();
    }

    public boolean tryConsume(String userId) {
        BucketConfiguration configuration = BucketConfiguration.builder()
                .addLimit(Bandwidth.classic(10, Refill.intervally(10, Duration.ofMinutes(1))))
                .build();
                
        Bucket bucket = proxyManager.builder().build(userId, configuration);
        return bucket.tryConsume(1);
    }
}
