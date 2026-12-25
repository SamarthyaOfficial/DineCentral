package com.dinecentral.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DietRulesTest {

    // spice, sugar, salt, fat, fried, dairy, gluten, nuts, egg, shellfish, fish, caffeine
    private static DishDiet diet(int spice, int sugar, int salt, int fat, boolean fried, boolean dairy, boolean gluten,
                                 boolean nuts, boolean egg, boolean shellfish, boolean fish, boolean caffeine) {
        return new DishDiet(1L, spice, sugar, salt, fat, fried, dairy, gluten, nuts, egg, shellfish, fish, caffeine);
    }

    private static final DishDiet CAKE = diet(0, 3, 0, 3, false, true, true, false, true, false, false, false);
    private static final DishDiet SALAD = diet(0, 0, 1, 1, false, false, false, false, false, false, false, false);
    private static final DishDiet WINGS = diet(3, 0, 3, 3, true, false, true, false, false, false, false, false);
    private static final DishDiet PESTO = diet(0, 0, 2, 3, false, true, true, true, true, false, false, false);

    private static Set<Condition> of(Condition... c) {
        Set<Condition> s = EnumSet.noneOf(Condition.class);
        s.addAll(Set.of(c));
        return s;
    }

    @Test
    void diabetesKeepsSugaryDishesOut() {
        assertThat(DietRules.allowed(of(Condition.DIABETES), CAKE, true)).isFalse();
        assertThat(DietRules.allowed(of(Condition.DIABETES), SALAD, true)).isTrue();
    }

    @Test
    void lowSaltAndGentleStomachRules() {
        assertThat(DietRules.allowed(of(Condition.HIGH_BLOOD_PRESSURE), WINGS, false)).isFalse();
        assertThat(DietRules.allowed(of(Condition.HIGH_BLOOD_PRESSURE), SALAD, true)).isTrue();
        assertThat(DietRules.allowed(of(Condition.ACID_REFLUX), WINGS, false)).isFalse(); // spicy and fried
        assertThat(DietRules.allowed(of(Condition.ACID_REFLUX), SALAD, true)).isTrue();
        assertThat(DietRules.allowed(of(Condition.HEART_CHOLESTEROL), WINGS, false)).isFalse();
    }

    @Test
    void allergiesExcludeTheAllergen() {
        assertThat(DietRules.allowed(of(Condition.NUT_ALLERGY), PESTO, true)).isFalse();
        assertThat(DietRules.allowed(of(Condition.EGG_ALLERGY), PESTO, true)).isFalse();
        assertThat(DietRules.allowed(of(Condition.LACTOSE_FREE), CAKE, true)).isFalse();
        assertThat(DietRules.allowed(of(Condition.GLUTEN_FREE), WINGS, false)).isFalse();
        assertThat(DietRules.allowed(of(Condition.NUT_ALLERGY, Condition.EGG_ALLERGY, Condition.GLUTEN_FREE), SALAD, true)).isTrue();
    }

    @Test
    void vegetarianUsesTheMenuFlag() {
        assertThat(DietRules.allowed(of(Condition.VEGETARIAN), SALAD, true)).isTrue();
        assertThat(DietRules.allowed(of(Condition.VEGETARIAN), SALAD, false)).isFalse();
    }

    @Test
    void everyChosenConditionMustHold() {
        // fine for diabetes, but heavy on salt: refused as soon as low-salt is also needed
        DishDiet saltyNoSugar = diet(0, 0, 3, 1, false, false, false, false, false, false, false, false);
        assertThat(DietRules.allowed(of(Condition.DIABETES), saltyNoSugar, true)).isTrue();
        assertThat(DietRules.allowed(of(Condition.DIABETES, Condition.HIGH_BLOOD_PRESSURE), saltyNoSugar, true)).isFalse();
    }

    @Test
    void aDishWithNoDietDataIsNeverSuggestedForACondition() {
        assertThat(DietRules.allowed(of(Condition.DIABETES), null, true)).isFalse();
    }

    @Test
    void reasonsListEachMatchedCondition() {
        assertThat(DietRules.reasons(of(Condition.DIABETES, Condition.NO_SPICE), SALAD)).containsExactly("Low in sugar", "Not spicy");
        assertThat(DietRules.reasons(of(), SALAD)).isEmpty();
    }
}
