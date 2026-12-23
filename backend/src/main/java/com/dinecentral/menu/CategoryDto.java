package com.dinecentral.menu;

/** API shape for a category. Note: no internal fields like sortOrder leak out. */
public record CategoryDto(Long id, String slug, String name, String emoji) {

    static CategoryDto from(Category c) {
        return new CategoryDto(c.getId(), c.getSlug(), c.getName(), c.getEmoji());
    }
}
