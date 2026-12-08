package com.restaurant.catalog.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.Map;

/**
 * Cấu hình RedisCacheManager với tuần tự hóa JSON, tiền tố khóa và thời gian sống (TTL) theo từng nhóm dữ liệu.
 */
@Configuration
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
public class RedisCacheConfig {

    static ObjectMapper createRedisObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.activateDefaultTyping(
                BasicPolymorphicTypeValidator.builder()
                        .allowIfSubType("com.restaurant.catalog.")
                        .allowIfSubType("java.util.")
                        .allowIfSubType("java.math.")
                        .allowIfSubType("java.time.")
                        .build(),
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );
        return mapper;
    }

    static GenericJackson2JsonRedisSerializer menuRedisValueSerializer() {
        return new GenericJackson2JsonRedisSerializer(createRedisObjectMapper());
    }

    @Bean
    public RedisCacheManager redisCacheManager(
            RedisConnectionFactory connectionFactory,
            @Value("${app.cache.key-prefix:bepviet:}") String keyPrefix,
            @Value("${app.cache.menu-list-ttl:10m}") Duration menuListTtl,
            @Value("${app.cache.menu-item-ttl:15m}") Duration menuItemTtl,
            @Value("${app.cache.menu-categories-ttl:30m}") Duration menuCategoriesTtl
    ) {
        GenericJackson2JsonRedisSerializer valueSerializer = menuRedisValueSerializer();
        StringRedisSerializer keySerializer = new StringRedisSerializer();

        RedisCacheConfiguration baseConfig = RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith(keyPrefix)
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(keySerializer))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(valueSerializer));

        Map<String, RedisCacheConfiguration> cacheConfigs = Map.of(
                CacheNames.MENU_LIST, baseConfig.entryTtl(menuListTtl),
                CacheNames.MENU_ITEM, baseConfig.entryTtl(menuItemTtl),
                CacheNames.MENU_CATEGORIES, baseConfig.entryTtl(menuCategoriesTtl)
        );

        // Không bật transactionAware() để mọi thao tác put/evict/clear luôn đi qua ResilientRedisCacheErrorHandler
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(baseConfig.entryTtl(menuListTtl))
                .withInitialCacheConfigurations(cacheConfigs)
                .build();
    }
}
