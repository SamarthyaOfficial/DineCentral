package com.dinecentral.assistant;

import com.dinecentral.menu.MenuItemDto;
import com.dinecentral.menu.MenuService;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads every dish together with its diet facts in one short database transaction (no AI call happens inside it). */
@Service
public class AssistantCatalog {

    public record Candidate(MenuItemDto item, DishDiet diet) {
    }

    private final MenuService menu;
    private final DishDietRepository diets;

    public AssistantCatalog(MenuService menu, DishDietRepository diets) {
        this.menu = menu;
        this.diets = diets;
    }

    @Transactional(readOnly = true)
    public List<Candidate> load() {
        Map<Long, DishDiet> byDish = diets.findAll().stream().collect(Collectors.toMap(DishDiet::getMenuItemId, Function.identity()));
        return menu.searchItems(null, null, null).stream().map(i -> new Candidate(i, byDish.get(i.id()))).toList();
    }
}
