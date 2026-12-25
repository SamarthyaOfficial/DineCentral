package com.dinecentral.menu;

import java.math.BigDecimal;

/** API shape for a menu item. We flatten the category into two fields the UI needs. */
public record MenuItemDto(
        Long id,
        String name,
        String description,
        BigDecimal price,
        boolean vegetarian,
        String categorySlug,
        String categoryName,
        String emoji,
        String imageUrl,
        String details) {

    static MenuItemDto from(MenuItem m) {
        return new MenuItemDto(
                m.getId(), m.getName(), m.getDescription(), m.getPrice(), m.isVegetarian(),
                m.getCategory().getSlug(), m.getCategory().getName(),
                m.getEmoji(), m.getImageUrl(), m.getDetails());
    }
}
