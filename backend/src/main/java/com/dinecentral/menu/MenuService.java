package com.dinecentral.menu;

import com.dinecentral.common.BadRequestException;
import com.dinecentral.common.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business layer for the menu. It converts entities to DTOs INSIDE the transaction, so lazy
 * relations can still be read. Controllers never see entities.
 */
@Service
@Transactional(readOnly = true)
public class MenuService {

    private final CategoryRepository categories;
    private final MenuItemRepository items;

    public MenuService(CategoryRepository categories, MenuItemRepository items) {
        this.categories = categories;
        this.items = items;
    }

    public List<CategoryDto> listCategories() {
        return categories.findAllByOrderBySortOrderAsc().stream().map(CategoryDto::from).toList();
    }

    /** All filters are optional; blank means "no filter". `diet` is veg, nonveg or blank. */
    public List<MenuItemDto> searchItems(String categorySlug, String query, String diet) {
        String d = normalizeDiet(diet);
        return items.search(normalize(categorySlug), normalize(query), d).stream()
                .map(MenuItemDto::from)
                .toList();
    }

    public MenuItemDto getItem(Long id) {
        return items.findByIdWithCategory(id)
                .map(MenuItemDto::from)
                .orElseThrow(() -> new NotFoundException("Menu item " + id + " not found"));
    }

    /** Returns "", "veg" or "nonveg"; anything else is a 400. Shared with mood search. */
    public static String normalizeDiet(String diet) {
        String d = normalize(diet).toLowerCase();
        if (!d.isEmpty() && !d.equals("veg") && !d.equals("nonveg")) {
            throw new BadRequestException("diet must be 'veg' or 'nonveg'");
        }
        return d;
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim();
    }
}
