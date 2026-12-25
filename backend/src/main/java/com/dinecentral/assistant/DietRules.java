package com.dinecentral.assistant;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Applies the conditions to a dish. Pure functions, so the safety logic is easy to test. */
public final class DietRules {

    private DietRules() {
    }

    /** True only if the dish satisfies EVERY chosen condition. A dish with no diet data is never suggested. */
    public static boolean allowed(Set<Condition> conditions, DishDiet diet, boolean vegetarian) {
        if (diet == null) {
            return false;
        }
        for (Condition c : conditions) {
            boolean ok = c == Condition.VEGETARIAN ? vegetarian : c.allows(diet);
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /** Plain-language reasons this dish fits, in a stable order. */
    public static List<String> reasons(Set<Condition> conditions, DishDiet diet) {
        List<String> out = new ArrayList<>();
        for (Condition c : Condition.values()) {
            if (conditions.contains(c)) {
                out.add(c.reason());
            }
        }
        return out;
    }
}
