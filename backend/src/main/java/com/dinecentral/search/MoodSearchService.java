package com.dinecentral.search;

import com.dinecentral.common.BadRequestException;
import com.dinecentral.common.SearchUnavailableException;
import com.dinecentral.menu.MenuItem;
import com.dinecentral.menu.MenuItemDto;
import com.dinecentral.menu.MenuItemRepository;
import com.dinecentral.menu.MenuService;
import com.dinecentral.search.MoodRanker.Candidate;
import com.dinecentral.search.MoodRanker.Ranked;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Smart search, step by step:
 *  1. expand slang into taste tags            ("chatpata" -> spicy, tangy)
 *  2. turn the text into coordinates          (embedding model)
 *  3. ask the database for the nearest dishes (pgvector)
 *  4. combine closeness with tag matches      (MoodRanker)
 *  5. load the dishes and return them with the reasons
 */
@Service
public class MoodSearchService {

    static final int MAX_QUERY_LENGTH = 200;
    static final int DEFAULT_LIMIT = 8;
    static final int MAX_LIMIT = 20;
    private static final int CANDIDATES_TO_CONSIDER = 20;

    private final MoodQueryExpander expander;
    private final TextEmbedder embedder;
    private final MoodSearchRepository vectors;
    private final MoodRanker ranker;
    private final MenuItemRepository items;

    public MoodSearchService(MoodQueryExpander expander, TextEmbedder embedder, MoodSearchRepository vectors,
                             MoodRanker ranker, MenuItemRepository items) {
        this.expander = expander;
        this.embedder = embedder;
        this.vectors = vectors;
        this.ranker = ranker;
        this.items = items;
    }

    @Transactional(readOnly = true)
    public List<MoodResultDto> search(String rawQuery, String diet, Integer limit) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        if (query.isEmpty()) {
            throw new BadRequestException("Please type what you are in the mood for");
        }
        if (query.length() > MAX_QUERY_LENGTH) {
            throw new BadRequestException("Search text is too long (max " + MAX_QUERY_LENGTH + " characters)");
        }
        String dietFilter = MenuService.normalizeDiet(diet);
        int n = limit == null ? DEFAULT_LIMIT : Math.max(1, Math.min(limit, MAX_LIMIT));

        var expanded = expander.expand(query);
        List<Candidate> candidates;
        try {
            float[] vector = embedder.embed(expanded.textToEmbed());
            candidates = vectors.nearest(vector, dietFilter, CANDIDATES_TO_CONSIDER, expanded.wantedTags());
        } catch (RuntimeException e) {
            throw new SearchUnavailableException("Smart search failed", e);
        }

        List<Ranked> ranked = ranker.rank(candidates, expanded.wantedTags(), n);
        if (ranked.isEmpty()) {
            return List.of();
        }
        Map<Long, MenuItem> byId = items.findAllWithCategory(ranked.stream().map(Ranked::id).toList()).stream()
                .collect(Collectors.toMap(MenuItem::getId, Function.identity()));
        return ranked.stream()
                .map(r -> new MoodResultDto(MenuItemDto.from(byId.get(r.id())), round(r.score()), r.matchedTags()))
                .toList();
    }

    private static double round(double v) {
        return java.math.BigDecimal.valueOf(v).setScale(3, RoundingMode.HALF_UP).doubleValue();
    }
}
