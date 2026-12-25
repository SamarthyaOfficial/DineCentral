package com.dinecentral.menu;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only menu API. */
@RestController
@RequestMapping("/api")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return menuService.listCategories();
    }

    /**
     * GET /api/menu-items?category=pizza&q=chicken&diet=veg
     * @RequestParam binds ?name=value from the URL; required = false makes it optional.
     */
    @GetMapping("/menu-items")
    public List<MenuItemDto> items(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String diet) {
        return menuService.searchItems(category, q, diet);
    }

    /** @PathVariable binds the {id} part of the URL. */
    @GetMapping("/menu-items/{id}")
    public MenuItemDto item(@PathVariable Long id) {
        return menuService.getItem(id);
    }
}
