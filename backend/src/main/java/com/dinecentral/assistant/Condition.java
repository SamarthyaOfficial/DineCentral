package com.dinecentral.assistant;

import java.util.function.Predicate;

/**
 * The health conditions, allergies and preferences the assistant understands, and the RULE for each one.
 *
 * The rules are deliberately plain code, not AI: whether a dish is allowed for a condition is decided here,
 * the same way every time, and tested. The AI model (when switched on) only chooses among dishes that already
 * passed these rules and words the answer.
 *
 * Be honest about the limits: the dish numbers are estimates, and a rule like "low sugar" does not look at
 * total carbohydrates. That is why every answer carries a disclaimer.
 */
public enum Condition {

    DIABETES("Diabetes", "Dishes low in sugar. This looks at sugar only, not total carbohydrates, so check portions with your doctor or dietitian.",
            "Low in sugar", d -> d.getSugar() <= 1),

    HIGH_BLOOD_PRESSURE("High blood pressure / low salt", "Dishes low in salt.",
            "Low in salt", d -> d.getSalt() <= 1),

    HEART_CHOLESTEROL("Heart / high cholesterol", "Lighter dishes that are not fried and not heavy in fat or salt.",
            "Light on fat, not fried", d -> d.getFat() <= 1 && !d.isFried() && d.getSalt() <= 2),

    ACID_REFLUX("Acid reflux / ulcer / gastritis", "Gentle dishes: not spicy, not fried, no caffeine, not too rich.",
            "Gentle on the stomach (mild, not fried)", d -> d.getSpice() == 0 && !d.isFried() && !d.isCaffeine() && d.getFat() <= 2),

    NO_SPICE("No spicy food", "Dishes with no heat at all.",
            "Not spicy", d -> d.getSpice() == 0),

    LACTOSE_FREE("Lactose intolerance / no dairy", "Dishes without milk, cheese, butter or cream.",
            "No dairy", d -> !d.isDairy()),

    GLUTEN_FREE("Gluten-free / coeliac", "Dishes without wheat. Ask staff about cross-contamination in the kitchen.",
            "No gluten ingredients", d -> !d.isGluten()),

    NUT_ALLERGY("Nut allergy", "Dishes without nuts. Ask staff about cross-contamination.",
            "No nuts", d -> !d.isNuts()),

    SHELLFISH_ALLERGY("Shellfish allergy", "Dishes without shellfish, squid or seafood of that kind.",
            "No shellfish", d -> !d.isShellfish()),

    EGG_ALLERGY("Egg allergy", "Dishes without egg.",
            "No egg", d -> !d.isEgg()),

    FISH_ALLERGY("Fish allergy", "Dishes without fish.",
            "No fish", d -> !d.isFish()),

    VEGETARIAN("Vegetarian", "Vegetarian dishes only.",
            "Vegetarian", d -> true); // decided by the menu item's own vegetarian flag, see DietRules

    private final String label;
    private final String description;
    private final String reason;
    private final Predicate<DishDiet> rule;

    Condition(String label, String description, String reason, Predicate<DishDiet> rule) {
        this.label = label;
        this.description = description;
        this.reason = reason;
        this.rule = rule;
    }

    public String label() { return label; }
    public String description() { return description; }
    /** Short plain phrase shown on a dish that satisfies this condition. */
    public String reason() { return reason; }
    boolean allows(DishDiet diet) { return rule.test(diet); }
}
