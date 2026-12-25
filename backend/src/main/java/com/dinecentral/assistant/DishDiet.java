package com.dinecentral.assistant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Dietary facts about one dish (one row per menu item). Scales 0..3 = none, low, medium, high.
 * These are the restaurant's ESTIMATES from the dish description, not verified nutrition data.
 */
@Entity
@Table(name = "dish_diet")
public class DishDiet {

    @Id
    @Column(name = "menu_item_id")
    private Long menuItemId;

    private int spice;
    private int sugar;
    private int salt;
    private int fat;
    private boolean fried;
    private boolean dairy;
    private boolean gluten;
    private boolean nuts;
    private boolean egg;
    private boolean shellfish;
    private boolean fish;
    private boolean caffeine;

    protected DishDiet() {
    }

    public DishDiet(Long menuItemId, int spice, int sugar, int salt, int fat, boolean fried, boolean dairy, boolean gluten,
                    boolean nuts, boolean egg, boolean shellfish, boolean fish, boolean caffeine) {
        this.menuItemId = menuItemId;
        this.spice = spice;
        this.sugar = sugar;
        this.salt = salt;
        this.fat = fat;
        this.fried = fried;
        this.dairy = dairy;
        this.gluten = gluten;
        this.nuts = nuts;
        this.egg = egg;
        this.shellfish = shellfish;
        this.fish = fish;
        this.caffeine = caffeine;
    }

    public Long getMenuItemId() { return menuItemId; }
    public int getSpice() { return spice; }
    public int getSugar() { return sugar; }
    public int getSalt() { return salt; }
    public int getFat() { return fat; }
    public boolean isFried() { return fried; }
    public boolean isDairy() { return dairy; }
    public boolean isGluten() { return gluten; }
    public boolean isNuts() { return nuts; }
    public boolean isEgg() { return egg; }
    public boolean isShellfish() { return shellfish; }
    public boolean isFish() { return fish; }
    public boolean isCaffeine() { return caffeine; }
}
