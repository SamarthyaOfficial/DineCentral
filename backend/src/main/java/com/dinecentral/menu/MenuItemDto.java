package com.dinecentral.menu;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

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
        String details,
        List<String> tasteTags) {

    public static MenuItemDto from(MenuItem m) {
        return new MenuItemDto(
                m.getId(), m.getName(), m.getDescription(), m.getPrice(), m.isVegetarian(),
                m.getCategory().getSlug(), m.getCategory().getName(),
                m.getEmoji(), m.getImageUrl(), m.getDetails(), splitTags(m.getTasteTags()));
    }

    private static List<String> splitTags(String tags) {
        return tags == null || tags.isBlank() ? List.of() : Arrays.stream(tags.split(",")).map(String::trim).toList();
    }
}
