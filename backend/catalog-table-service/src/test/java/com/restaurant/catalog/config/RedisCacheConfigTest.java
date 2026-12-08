package com.restaurant.catalog.config;

import com.restaurant.catalog.entity.MenuItem;
import com.restaurant.catalog.entity.MenuItemStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class RedisCacheConfigTest {

    @Test
    @DisplayName("MenuCacheKeys chuẩn hóa khóa cache danh sách thực đơn nhất quán")
    void normalizesMenuListKeys() {
        assertEquals("status:AVAILABLE:cat:ALL", MenuCacheKeys.menuListKey(null, null));
        assertEquals("status:AVAILABLE:cat:ALL", MenuCacheKeys.menuListKey("  ", MenuItemStatus.AVAILABLE));
        assertEquals("status:AVAILABLE:cat:ALL", MenuCacheKeys.menuListKey("all", null));
        assertEquals("status:OUT_OF_STOCK:cat:khai vị", MenuCacheKeys.menuListKey("  Khai Vị ", MenuItemStatus.OUT_OF_STOCK));
    }

    @Test
    @DisplayName("Serializer JSON tuần tự hóa và giải tuần tự hóa MenuItem, List<MenuItem> và List<String> chính xác")
    void serializesAndDeserializesMenuObjects() {
        GenericJackson2JsonRedisSerializer serializer = RedisCacheConfig.menuRedisValueSerializer();

        MenuItem item = MenuItem.builder()
                .id(10L)
                .name("Cơm niêu cá kho tộ")
                .price(new BigDecimal("145000.00"))
                .description("Đặc sản truyền thống Bếp Việt")
                .category("Món chính & Cơm niêu")
                .imageUrl("https://example.com/comnieu.jpg")
                .status(MenuItemStatus.AVAILABLE)
                .createdAt(Instant.parse("2026-10-15T10:15:30Z"))
                .updatedAt(Instant.parse("2026-10-15T11:00:00Z"))
                .build();

        byte[] itemBytes = serializer.serialize(item);
        assertNotNull(itemBytes);
        Object deserializedItem = serializer.deserialize(itemBytes);
        assertInstanceOf(MenuItem.class, deserializedItem);
        MenuItem restoredItem = (MenuItem) deserializedItem;
        assertEquals(item.getId(), restoredItem.getId());
        assertEquals(item.getName(), restoredItem.getName());
        assertEquals(0, item.getPrice().compareTo(restoredItem.getPrice()));
        assertEquals(item.getStatus(), restoredItem.getStatus());
        assertEquals(item.getCreatedAt(), restoredItem.getCreatedAt());

        ArrayList<MenuItem> itemList = new ArrayList<>(List.of(item));
        byte[] listBytes = serializer.serialize(itemList);
        Object deserializedList = serializer.deserialize(listBytes);
        assertInstanceOf(List.class, deserializedList);
        @SuppressWarnings("unchecked")
        List<MenuItem> restoredList = (List<MenuItem>) deserializedList;
        assertEquals(1, restoredList.size());
        assertEquals("Cơm niêu cá kho tộ", restoredList.get(0).getName());

        ArrayList<String> categories = new ArrayList<>(List.of("Khai vị", "Lẩu & Canh"));
        byte[] categoryBytes = serializer.serialize(categories);
        Object deserializedCategories = serializer.deserialize(categoryBytes);
        assertInstanceOf(List.class, deserializedCategories);
        assertEquals(categories, deserializedCategories);
    }

    @Test
    @DisplayName("ResilientRedisCacheErrorHandler không ném ngoại lệ khi Redis gặp sự cố")
    void resilientErrorHandlerDoesNotThrow() {
        ResilientRedisCacheErrorHandler handler = new ResilientRedisCacheErrorHandler();
        Cache cache = mock(Cache.class);
        RuntimeException redisDown = new RuntimeException("Connection refused");

        assertDoesNotThrow(() -> handler.handleCacheGetError(redisDown, cache, "key"));
        assertDoesNotThrow(() -> handler.handleCachePutError(redisDown, cache, "key", "value"));
        assertDoesNotThrow(() -> handler.handleCacheEvictError(redisDown, cache, "key"));
        assertDoesNotThrow(() -> handler.handleCacheClearError(redisDown, cache));
    }

    @Test
    @DisplayName("RedisCacheConfig khởi tạo RedisCacheManager với các tên cache đã cấu hình")
    void createsRedisCacheManagerWithExpectedCaches() {
        RedisCacheConfig config = new RedisCacheConfig();
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        RedisCacheManager cacheManager = config.redisCacheManager(
                connectionFactory,
                "bepviet:",
                Duration.ofMinutes(10),
                Duration.ofMinutes(15),
                Duration.ofMinutes(30)
        );
        cacheManager.afterPropertiesSet();

        assertNotNull(cacheManager);
        assertTrue(cacheManager.getCacheNames().containsAll(List.of(
                CacheNames.MENU_LIST,
                CacheNames.MENU_ITEM,
                CacheNames.MENU_CATEGORIES
        )));

        Cache menuListCache = cacheManager.getCache(CacheNames.MENU_LIST);
        RedisCache redisCache = assertInstanceOf(RedisCache.class, menuListCache);
        assertEquals(Duration.ofMinutes(10), redisCache.getCacheConfiguration().getTtl());

        Cache menuItemCache = cacheManager.getCache(CacheNames.MENU_ITEM);
        RedisCache itemRedisCache = assertInstanceOf(RedisCache.class, menuItemCache);
        assertEquals(Duration.ofMinutes(15), itemRedisCache.getCacheConfiguration().getTtl());

        Cache categoriesCache = cacheManager.getCache(CacheNames.MENU_CATEGORIES);
        RedisCache categoriesRedisCache = assertInstanceOf(RedisCache.class, categoriesCache);
        assertEquals(Duration.ofMinutes(30), categoriesRedisCache.getCacheConfiguration().getTtl());
    }
}
