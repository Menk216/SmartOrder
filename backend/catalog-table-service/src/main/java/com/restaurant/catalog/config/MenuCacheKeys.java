package com.restaurant.catalog.config;

import com.restaurant.catalog.entity.MenuItemStatus;

import java.util.Locale;

/**
 * Chuẩn hóa khóa (Cache Key) cho danh sách thực đơn nhằm tránh phân mảnh bộ nhớ đệm.
 */
public final class MenuCacheKeys {

    private MenuCacheKeys() {
    }

    public static String menuListKey(String category, MenuItemStatus status) {
        String normalizedStatus = (status != null) ? status.name() : MenuItemStatus.AVAILABLE.name();
        String normalizedCategory = "ALL";
        if (category != null && !category.isBlank()) {
            String trimmed = category.trim();
            if (!"ALL".equalsIgnoreCase(trimmed)) {
                normalizedCategory = trimmed.toLowerCase(Locale.ROOT);
            }
        }
        return "status:" + normalizedStatus + ":cat:" + normalizedCategory;
    }
}
