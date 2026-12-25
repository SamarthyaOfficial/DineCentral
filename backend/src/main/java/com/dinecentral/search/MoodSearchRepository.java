package com.dinecentral.search;

import com.dinecentral.search.MoodRanker.Candidate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The vector query. We use plain SQL here (JdbcClient) rather than JPA: pgvector's operators are
 * not JPA concepts, and a small hand-written query is the clearest way to show what is happening.
 */
@Repository
public class MoodSearchRepository {

    private final JdbcClient jdbc;

    public MoodSearchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * "<=>" is pgvector's COSINE DISTANCE operator: 0 = pointing the same way (same meaning),
     * 1 = unrelated, 2 = opposite. Similarity = 1 - distance. ORDER BY distance gives the nearest
     * dishes first. (On a big menu the HNSW index speeds up the nearest-N part.)
     */
    public List<Candidate> nearest(float[] queryVector, String diet, int howMany, Set<String> wantedTags) {
        // HYBRID retrieval: the nearest dishes by meaning, UNION every dish carrying a requested taste
        // tag. The tag branch guarantees an obvious match is never missed just because it did not
        // make the "nearest N" cut. (string_to_array(...) && ... means "the two lists overlap".)
        return jdbc.sql("""
                        WITH scored AS (
                            SELECT id, taste_tags, 1 - (embedding <=> CAST(:v AS vector)) AS similarity
                            FROM menu_items
                            WHERE available = true
                              AND embedding IS NOT NULL
                              AND (:diet = '' OR (:diet = 'veg' AND vegetarian = true) OR (:diet = 'nonveg' AND vegetarian = false))
                        )
                        (SELECT * FROM scored ORDER BY similarity DESC LIMIT :n)
                        UNION
                        (SELECT * FROM scored WHERE string_to_array(taste_tags, ',') && string_to_array(:tags, ','))
                        """)
                .param("v", VectorFormat.toLiteral(queryVector))
                .param("diet", diet)
                .param("n", howMany)
                .param("tags", String.join(",", wantedTags))
                .query((rs, row) -> new Candidate(rs.getLong("id"), rs.getDouble("similarity"), tags(rs.getString("taste_tags"))))
                .list();
    }

    private static Set<String> tags(String csv) {
        return csv == null || csv.isBlank()
                ? Set.of()
                : Arrays.stream(csv.split(",")).map(String::trim).collect(Collectors.toSet());
    }
}
