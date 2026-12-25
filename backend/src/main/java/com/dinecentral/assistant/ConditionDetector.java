package com.dinecentral.assistant;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Notices conditions people mention in plain words ("I have diabetes", "my dad can't eat spicy food").
 * Simple keyword matching on purpose: it errs on the side of MORE restriction (a mention of "no dairy"
 * is enough), which is the safe direction. The tick-boxes in the app are the precise way to choose.
 */
public final class ConditionDetector {

    private static final Map<Condition, Pattern> PATTERNS = Map.ofEntries(
            Map.entry(Condition.DIABETES, p("diabet|blood sugar|sugar patient|\\bsugar free\\b|low sugar|no sugar")),
            Map.entry(Condition.HIGH_BLOOD_PRESSURE, p("blood pressure|hypertens|low[ -]salt|less salt|no salt|salt[ -]free|sodium|\\bbp\\b")),
            Map.entry(Condition.HEART_CHOLESTEROL, p("cholesterol|heart|cardiac|low[ -]fat|less oil|not oily")),
            Map.entry(Condition.ACID_REFLUX, p("acid reflux|\\breflux\\b|gerd|ulcer|gastritis|acidity|\\bacidic\\b|heartburn")),
            Map.entry(Condition.NO_SPICE, p("non[ -]?spicy|not spicy|no spic|without spic|mild\\b|bland|can'?t eat spic|cannot eat spic|no chil+i|less spic")),
            Map.entry(Condition.LACTOSE_FREE, p("lactose|dairy[ -]free|no dairy|no milk|no cheese|milk allerg|dairy allerg")),
            Map.entry(Condition.GLUTEN_FREE, p("gluten|celiac|coeliac|wheat allerg")),
            Map.entry(Condition.NUT_ALLERGY, p("nut allerg|peanut|tree nut|allergic to (the )?nuts?|no nuts")),
            Map.entry(Condition.SHELLFISH_ALLERGY, p("shellfish|prawn allerg|shrimp allerg|allergic to (prawn|shrimp|seafood)")),
            Map.entry(Condition.EGG_ALLERGY, p("egg allerg|allergic to eggs?|no eggs?")),
            Map.entry(Condition.FISH_ALLERGY, p("(?<!shell)fish allerg|allergic to fish")),
            Map.entry(Condition.VEGETARIAN, p("vegetarian|veggie|pure veg|\\bveg only\\b|no meat")));

    private ConditionDetector() {
    }

    private static Pattern p(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }

    public static Set<Condition> detect(String text) {
        Set<Condition> found = EnumSet.noneOf(Condition.class);
        if (text == null || text.isBlank()) {
            return found;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        PATTERNS.forEach((condition, pattern) -> {
            if (pattern.matcher(lower).find()) {
                found.add(condition);
            }
        });
        return found;
    }
}
