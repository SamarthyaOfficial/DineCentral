package com.dinecentral.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.dinecentral.search.MoodRanker.Candidate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The scoring rules, tested with made-up numbers: no database and no AI model needed. */
class MoodRankerTest {

    private final MoodRanker ranker = new MoodRanker();

    private static Candidate dish(long id, double similarity, String... tags) {
        return new Candidate(id, similarity, Set.of(tags));
    }

    @Test
    void matchedTagsBoostTheScoreAndExplainTheMatch() {
        var ranked = ranker.rank(List.of(dish(1, 0.60, "spicy", "tangy")), Set.of("spicy", "tangy"), 5);
        assertThat(ranked).hasSize(1);
        assertThat(ranked.get(0).score()).isEqualTo(0.60 + 2 * MoodRanker.TAG_BOOST, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(ranked.get(0).matchedTags()).containsExactly("spicy", "tangy");
    }

    @Test
    void aTaggedDishCanOutrankAClosererUntaggedOne() {
        var ranked = ranker.rank(List.of(dish(1, 0.70), dish(2, 0.55, "spicy", "tangy", "fiery")), Set.of("spicy", "tangy", "fiery"), 5);
        assertThat(ranked).extracting(MoodRanker.Ranked::id).containsExactly(2L, 1L);
    }

    @Test
    void boostStopsCountingAfterThreeTags() {
        var ranked = ranker.rank(List.of(dish(1, 0.50, "a", "b", "c", "d", "e")), Set.of("a", "b", "c", "d", "e"), 5);
        assertThat(ranked.get(0).score()).isEqualTo(0.50 + 3 * MoodRanker.TAG_BOOST, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void whenTasteWordsWereRecognisedWeakUntaggedMatchesAreDropped() {
        var ranked = ranker.rank(
                List.of(dish(1, 0.45), dish(2, 0.62), dish(3, 0.40, "spicy")),
                Set.of("spicy"), 5);
        // 1 is too weak without a tag; 2 is strong enough on its own; 3 is kept for its tag
        assertThat(ranked).extracting(MoodRanker.Ranked::id).containsExactlyInAnyOrder(2L, 3L);
    }

    @Test
    void forFreeTextASimilarityFloorApplies() {
        var ranked = ranker.rank(List.of(dish(1, 0.40), dish(2, 0.20)), Set.of(), 5);
        assertThat(ranked).extracting(MoodRanker.Ranked::id).containsExactly(1L);
    }

    @Test
    void gibberishWithNothingCloseGivesNoResults() {
        assertThat(ranker.rank(List.of(dish(1, 0.10), dish(2, 0.05)), Set.of(), 5)).isEmpty();
    }

    @Test
    void respectsTheLimitAndSortsBestFirst() {
        var ranked = ranker.rank(List.of(dish(1, 0.5), dish(2, 0.9), dish(3, 0.7)), Set.of(), 2);
        assertThat(ranked).extracting(MoodRanker.Ranked::id).containsExactly(2L, 3L);
    }
}
