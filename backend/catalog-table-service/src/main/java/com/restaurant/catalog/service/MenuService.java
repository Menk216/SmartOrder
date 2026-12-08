package com.restaurant.catalog.service;

import com.restaurant.catalog.config.CacheNames;
import com.restaurant.catalog.dto.MenuItemRequest;
import com.restaurant.catalog.entity.MenuItem;
import com.restaurant.catalog.entity.MenuItemStatus;
import com.restaurant.catalog.exception.ResourceNotFoundException;
import com.restaurant.catalog.repository.MenuItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Service xử lý nghiệp vụ Thực đơn (Menu Item) cho Catalog Service.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class MenuService {

    private final MenuItemRepository menuItemRepository;

    @Cacheable(
            cacheNames = CacheNames.MENU_LIST,
            key = "T(com.restaurant.catalog.config.MenuCacheKeys).menuListKey(#category, #status)",
            condition = "#keyword == null || #keyword.isBlank()"
    )
    public List<MenuItem> getAllMenuItems(String category, String keyword, MenuItemStatus status) {
        MenuItemStatus targetStatus = (status != null) ? status : MenuItemStatus.AVAILABLE;
        log.debug("Truy vấn CSDL danh sách thực đơn (category='{}', keyword='{}', status={})", category, keyword, targetStatus);

        if (keyword != null && !keyword.isBlank()) {
            return new ArrayList<>(menuItemRepository.findByNameContainingIgnoreCaseAndStatus(keyword.trim(), targetStatus));
        }

        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category.trim())) {
            return new ArrayList<>(menuItemRepository.findByCategoryAndStatus(category.trim(), targetStatus));
        }

        return new ArrayList<>(menuItemRepository.findByStatus(targetStatus));
    }

    public List<MenuItem> getAllMenuItemsAdmin(String category, String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            return menuItemRepository.findAll().stream()
                    .filter(m -> m.getName().toLowerCase().contains(keyword.trim().toLowerCase()))
                    .filter(m -> category == null || category.isBlank() || "ALL".equalsIgnoreCase(category) || m.getCategory().equalsIgnoreCase(category.trim()))
                    .toList();
        }

        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category.trim())) {
            return menuItemRepository.findAll().stream()
                    .filter(m -> m.getCategory().equalsIgnoreCase(category.trim()))
                    .toList();
        }

        return menuItemRepository.findAll();
    }

    @Cacheable(cacheNames = CacheNames.MENU_ITEM, key = "#id")
    public MenuItem getMenuItemById(Long id) {
        log.debug("Truy vấn CSDL chi tiết món ăn ID={}", id);
        return findMenuItemEntityById(id);
    }

    @Cacheable(cacheNames = CacheNames.MENU_CATEGORIES, key = "'all'")
    public List<String> getDistinctCategories() {
        log.debug("Truy vấn CSDL danh sách danh mục thực đơn");
        return new ArrayList<>(menuItemRepository.findDistinctCategories());
    }

    @Transactional
    @Caching(
            put = @CachePut(cacheNames = CacheNames.MENU_ITEM, key = "#result.id"),
            evict = {
                    @CacheEvict(cacheNames = CacheNames.MENU_LIST, allEntries = true),
                    @CacheEvict(cacheNames = CacheNames.MENU_CATEGORIES, allEntries = true)
            }
    )
    public MenuItem createMenuItem(MenuItemRequest request) {
        MenuItem menuItem = MenuItem.builder()
                .name(request.getName().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : "")
                .price(request.getPrice())
                .category(request.getCategory().trim())
                .imageUrl(request.getImageUrl() != null && !request.getImageUrl().isBlank() ? request.getImageUrl().trim() : "")
                .status(request.getStatus() != null ? request.getStatus() : MenuItemStatus.AVAILABLE)
                .build();

        MenuItem saved = menuItemRepository.save(menuItem);
        log.info("Đã tạo mới món ăn: ID={}, Tên='{}'", saved.getId(), saved.getName());
        return saved;
    }

    @Transactional
    @Caching(
            put = @CachePut(cacheNames = CacheNames.MENU_ITEM, key = "#result.id"),
            evict = {
                    @CacheEvict(cacheNames = CacheNames.MENU_LIST, allEntries = true),
                    @CacheEvict(cacheNames = CacheNames.MENU_CATEGORIES, allEntries = true)
            }
    )
    public MenuItem updateMenuItem(Long id, MenuItemRequest request) {
        MenuItem menuItem = findMenuItemEntityById(id);

        menuItem.setName(request.getName().trim());
        menuItem.setDescription(request.getDescription() != null ? request.getDescription().trim() : "");
        menuItem.setPrice(request.getPrice());
        menuItem.setCategory(request.getCategory().trim());
        if (request.getImageUrl() != null) {
            menuItem.setImageUrl(request.getImageUrl().trim());
        }
        if (request.getStatus() != null) {
            menuItem.setStatus(request.getStatus());
        }

        MenuItem updated = menuItemRepository.save(menuItem);
        log.info("Đã cập nhật món ăn: ID={}, Tên='{}'", updated.getId(), updated.getName());
        return updated;
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.MENU_ITEM, key = "#id"),
            @CacheEvict(cacheNames = CacheNames.MENU_LIST, allEntries = true),
            @CacheEvict(cacheNames = CacheNames.MENU_CATEGORIES, allEntries = true)
    })
    public void deleteMenuItem(Long id) {
        MenuItem menuItem = findMenuItemEntityById(id);
        menuItemRepository.delete(menuItem);
        log.info("Đã xóa món ăn thành công: ID={}", id);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.MENU_LIST, allEntries = true),
            @CacheEvict(cacheNames = CacheNames.MENU_ITEM, allEntries = true),
            @CacheEvict(cacheNames = CacheNames.MENU_CATEGORIES, allEntries = true)
    })
    public void evictAllMenuCaches() {
        log.info("Đã làm mới toàn bộ bộ nhớ đệm thực đơn Redis.");
    }

    private MenuItem findMenuItemEntityById(Long id) {
        return menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy món ăn với mã ID: " + id));
    }
}
