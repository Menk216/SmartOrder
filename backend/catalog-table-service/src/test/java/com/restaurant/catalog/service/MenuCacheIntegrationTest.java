package com.restaurant.catalog.service;

import com.restaurant.catalog.config.CacheNames;
import com.restaurant.catalog.dto.MenuItemRequest;
import com.restaurant.catalog.entity.MenuItem;
import com.restaurant.catalog.entity.MenuItemStatus;
import com.restaurant.catalog.repository.MenuItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.cache.type=simple")
class MenuCacheIntegrationTest {

    @Autowired
    private MenuService menuService;

    @Autowired
    private CacheManager cacheManager;

    @MockitoSpyBean
    private MenuItemRepository menuItemRepository;

    private MenuItem savedItem;

    @BeforeEach
    void setUp() {
        clearCaches();
        menuItemRepository.deleteAll();

        savedItem = menuItemRepository.save(MenuItem.builder()
                .name("Cá bớp kho tộ")
                .price(new BigDecimal("229000"))
                .category("Món chính & Cơm niêu")
                .description("Cá bớp kho tộ đậm đà")
                .imageUrl("https://example.com/cabop.jpg")
                .status(MenuItemStatus.AVAILABLE)
                .build());

        clearCaches();
        reset(menuItemRepository);
    }

    private void clearCaches() {
        for (String name : List.of(CacheNames.MENU_LIST, CacheNames.MENU_ITEM, CacheNames.MENU_CATEGORIES)) {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        }
    }

    @Test
    @DisplayName("Đọc danh sách món ăn lần thứ hai truy xuất từ Cache và chuẩn hóa khóa ALL")
    void cachesMenuListAndNormalizesDefaultKey() {
        List<MenuItem> first = menuService.getAllMenuItems(null, null, null);
        List<MenuItem> second = menuService.getAllMenuItems("ALL", " ", MenuItemStatus.AVAILABLE);

        assertEquals(1, first.size());
        assertEquals(1, second.size());
        verify(menuItemRepository, times(1)).findByStatus(MenuItemStatus.AVAILABLE);
    }

    @Test
    @DisplayName("Tìm kiếm theo từ khóa bỏ qua bộ nhớ đệm để tránh bùng nổ khóa cache")
    void bypassesCacheWhenKeywordIsProvided() {
        menuService.getAllMenuItems(null, "cá", null);
        menuService.getAllMenuItems(null, "cá", null);

        verify(menuItemRepository, times(2)).findByNameContainingIgnoreCaseAndStatus("cá", MenuItemStatus.AVAILABLE);
    }

    @Test
    @DisplayName("Đọc chi tiết món ăn và danh mục món được lưu vào Cache")
    void cachesMenuItemByIdAndCategories() {
        MenuItem firstItem = menuService.getMenuItemById(savedItem.getId());
        MenuItem secondItem = menuService.getMenuItemById(savedItem.getId());
        assertEquals(firstItem.getName(), secondItem.getName());
        verify(menuItemRepository, times(1)).findById(savedItem.getId());

        List<String> firstCats = menuService.getDistinctCategories();
        List<String> secondCats = menuService.getDistinctCategories();
        assertEquals(firstCats, secondCats);
        verify(menuItemRepository, times(1)).findDistinctCategories();
    }

    @Test
    @DisplayName("Tạo, cập nhật và xóa món ăn tự động làm mới hoặc xóa bộ nhớ đệm tương ứng")
    void updatesAndEvictsCacheOnMutations() {
        // Làm ấm bộ nhớ đệm
        assertEquals(1, menuService.getAllMenuItems(null, null, null).size());
        assertEquals(1, menuService.getDistinctCategories().size());

        // Tạo món mới: danh sách và danh mục bị xóa để nạp lại, món mới có sẵn trong cache chi tiết
        MenuItem created = menuService.createMenuItem(MenuItemRequest.builder()
                .name("Canh chua cá bớp")
                .price(new BigDecimal("199000"))
                .category("Lẩu & Canh")
                .description("Canh chua thanh mát")
                .status(MenuItemStatus.AVAILABLE)
                .build());

        List<MenuItem> afterCreate = menuService.getAllMenuItems(null, null, null);
        assertEquals(2, afterCreate.size());
        assertEquals(2, menuService.getDistinctCategories().size());

        reset(menuItemRepository);
        MenuItem cachedCreated = menuService.getMenuItemById(created.getId());
        assertEquals("Canh chua cá bớp", cachedCreated.getName());
        verify(menuItemRepository, never()).findById(created.getId());

        // Cập nhật món: cache chi tiết được cập nhật, danh sách bị vô hiệu hóa
        menuService.updateMenuItem(created.getId(), MenuItemRequest.builder()
                .name("Canh chua cá bớp đặc biệt")
                .price(new BigDecimal("219000"))
                .category("Lẩu & Canh")
                .description("Canh chua thanh mát")
                .status(MenuItemStatus.AVAILABLE)
                .build());

        reset(menuItemRepository);
        MenuItem updatedFromCache = menuService.getMenuItemById(created.getId());
        assertEquals("Canh chua cá bớp đặc biệt", updatedFromCache.getName());
        verify(menuItemRepository, never()).findById(created.getId());

        List<MenuItem> afterUpdate = menuService.getAllMenuItems(null, null, null);
        assertTrue(afterUpdate.stream().anyMatch(m -> "Canh chua cá bớp đặc biệt".equals(m.getName())));
        verify(menuItemRepository, times(1)).findByStatus(MenuItemStatus.AVAILABLE);

        // Xóa món và xóa toàn bộ cache thủ công
        menuService.deleteMenuItem(created.getId());
        assertEquals(1, menuService.getAllMenuItems(null, null, null).size());

        menuService.evictAllMenuCaches();
        reset(menuItemRepository);
        menuService.getAllMenuItems(null, null, null);
        verify(menuItemRepository, times(1)).findByStatus(MenuItemStatus.AVAILABLE);
    }
}
