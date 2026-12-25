package com.dinecentral.search;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * The "safety net" for words a small English model may not understand, such as Hindi slang typed
 * in English letters ("chatpata"), or phrases like "sugar rush". Each known word or phrase maps to
 * plain taste tags. We (1) add those tags to the text we embed, and (2) remember them so dishes
 * carrying those tags get a boost and can explain why they matched.
 */
@Component
public class MoodQueryExpander {

    /** What the search should embed, and which taste tags the user seems to be asking for. */
    public record Expanded(String textToEmbed, Set<String> wantedTags) {
    }

    // phrase -> taste tags. Longer phrases are listed first so they win over their parts.
    private static final Map<String, List<String>> SYNONYMS = new LinkedHashMap<>();

    static {
        add("khatta meetha", "tangy", "sweet");
        add("sugar rush", "sweet", "sugar-rush", "dessert");
        add("sweet tooth", "sweet", "sugar-rush", "dessert");
        add("sugar craving", "sweet", "sugar-rush", "dessert");
        add("sweet craving", "sweet", "sugar-rush", "dessert");
        add("something sweet", "sweet", "dessert");
        add("comfort food", "comfort", "hearty", "warm");
        add("ghar jaisa", "comfort", "hearty", "warm");
        add("treat yourself", "indulgent", "rich");
        add("wake me up", "coffee", "caffeinated", "strong");
        add("hot and spicy", "spicy", "fiery");
        add("with a kick", "spicy", "fiery");
        add("cool down", "refreshing", "cold");
        add("cool me down", "refreshing", "cold");
        add("cool me off", "refreshing", "cold");
        add("low calorie", "light", "fresh");
        add("chatpata", "spicy", "tangy");
        add("chatpati", "spicy", "tangy");
        add("chatpate", "spicy", "tangy");
        add("teekha", "spicy");
        add("teekhi", "spicy");
        add("tikha", "spicy");
        add("mirchi", "spicy");
        add("masaledar", "spicy", "aromatic");
        add("masala", "spicy", "aromatic");
        add("khatta", "tangy");
        add("khatti", "tangy");
        add("meetha", "sweet", "dessert");
        add("meethi", "sweet", "dessert");
        add("mithai", "sweet", "dessert");
        add("namkeen", "salty", "crispy", "savory");
        add("kurkura", "crispy");
        add("thanda", "cold", "refreshing");
        add("thandi", "cold", "refreshing");
        add("garam", "warm");
        add("fiery", "spicy", "fiery");
        add("burning", "spicy", "fiery");
        add("zesty", "tangy", "zesty");
        add("citrusy", "citrus", "tangy");
        add("sour", "tangy");
        add("sugary", "sweet", "sugar-rush");
        add("cooling", "refreshing", "cold");
        add("thirsty", "refreshing", "cold");
        add("healthy", "light", "fresh");
        add("crunchy", "crispy", "crunchy");
        add("filling", "hearty");
        add("heavy", "hearty", "rich");
        add("hungry", "hearty");
        add("cozy", "comfort", "warm");
        add("comforting", "comfort", "warm");
        add("guilty", "indulgent", "rich");
        add("fish", "seafood");
        add("bbq", "smoky");
        add("barbecue", "smoky");
        add("chocolate", "chocolatey", "sweet");
        add("caffeine", "caffeinated", "coffee");
    }

    /** The plain taste words used in the menu. A query containing one directly also counts. */
    private static final Set<String> VOCABULARY = Set.of(
            "spicy", "fiery", "tangy", "sweet", "savory", "salty", "creamy", "cheesy", "crispy", "smoky", "fresh",
            "light", "hearty", "comfort", "refreshing", "bitter", "rich", "herby", "fried", "sugar-rush", "indulgent",
            "cold", "warm", "caffeinated", "coffee", "dessert", "fizzy", "citrus", "fruity", "nutty", "buttery",
            "garlicky", "peppery", "juicy", "earthy", "seafood", "chocolatey", "zesty", "crunchy", "mild", "strong");

    private static void add(String phrase, String... tags) {
        SYNONYMS.put(phrase, List.of(tags));
    }

    public Expanded expand(String rawQuery) {
        String query = rawQuery.toLowerCase(Locale.ROOT).trim();
        Set<String> wanted = new LinkedHashSet<>();

        for (var entry : SYNONYMS.entrySet()) {
            if (containsWord(query, entry.getKey())) {
                wanted.addAll(entry.getValue());
            }
        }
        for (String word : query.split("[^a-z-]+")) {
            if (VOCABULARY.contains(word)) {
                wanted.add(word);
            }
        }

        List<String> parts = new ArrayList<>();
        parts.add(rawQuery.trim());
        if (!wanted.isEmpty()) {
            parts.add("Taste: " + String.join(", ", wanted) + ".");
        }
        return new Expanded(String.join(" ", parts), wanted);
    }

    /** Whole-word match, so "hot" does not match inside "hotdog" and "fish" not inside "selfish". */
    private static boolean containsWord(String text, String phrase) {
        return Pattern.compile("(?<![a-z])" + Pattern.quote(phrase) + "(?![a-z])").matcher(text).find();
    }
}
