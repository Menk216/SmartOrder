package com.restaurant.catalog.config;

/**
 * Định nghĩa tên các vùng đệm (Cache Names) cho Catalog Service.
 */
public final class CacheNames {

    public static final String MENU_LIST = "menu:list";
    public static final String MENU_ITEM = "menu:item";
    public static final String MENU_CATEGORIES = "menu:categories";

    private CacheNames() {
    }
}
