package com.dinecentral.search;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Pure scoring logic (no database, no AI): turns "how close on the map" plus "how many taste tags
 * matched" into a final ranking. Kept separate so the rules are easy to read and test.
 *
 *   final score = similarity + 0.08 per matched tag (at most 3 tags count)
 *
 * Which dishes are kept depends on whether we recognised any taste words in the query:
 *  - Taste words recognised ("spicy", "chatpata"): keep dishes that carry a matching tag, plus any
 *    dish that is VERY close on the map. Weakly-similar dishes would only add noise.
 *  - Free text ("I am so hungry", "tiramisu"): there are no tags to lean on, so keep dishes that
 *    are reasonably close on the map.
 * The tags rescue words the AI misunderstands; the AI can still surface surprising matches.
 */
@Component
public class MoodRanker {

    static final double TAG_BOOST = 0.08;
    static final int MAX_TAGS_COUNTED = 3;
    static final double MIN_SIMILARITY_FREE_TEXT = 0.33;
    static final double MIN_SIMILARITY_WITH_TAGS = 0.55;

    /** A dish found by the vector query. */
    public record Candidate(long id, double similarity, Set<String> tags) {
    }

    public record Ranked(long id, double score, List<String> matchedTags) {
    }

    public List<Ranked> rank(List<Candidate> candidates, Set<String> wantedTags, int limit) {
        List<Ranked> result = new ArrayList<>();
        for (Candidate c : candidates) {
            List<String> matched = c.tags().stream().filter(wantedTags::contains).sorted().toList();
            double minSimilarity = wantedTags.isEmpty() ? MIN_SIMILARITY_FREE_TEXT : MIN_SIMILARITY_WITH_TAGS;
            if (matched.isEmpty() && c.similarity() < minSimilarity) {
                continue;
            }
            double score = c.similarity() + TAG_BOOST * Math.min(matched.size(), MAX_TAGS_COUNTED);
            result.add(new Ranked(c.id(), score, matched));
        }
        result.sort(Comparator.comparingDouble(Ranked::score).reversed());
        return result.size() > limit ? result.subList(0, limit) : result;
    }
}
