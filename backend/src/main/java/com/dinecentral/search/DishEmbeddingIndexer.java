package com.dinecentral.search;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Computes each dish's coordinates on the map of meanings and stores them in the database.
 * Runs at startup, AFTER the database migrations. Only dishes whose text changed (or that have
 * no vector yet) are embedded, so restarts are fast and idempotent.
 *
 * Why not in a SQL migration? Embeddings are produced by Java code (the model), not by SQL.
 */
@Component
public class DishEmbeddingIndexer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DishEmbeddingIndexer.class);

    private final JdbcClient jdbc;
    private final TextEmbedder embedder;

    public DishEmbeddingIndexer(JdbcClient jdbc, TextEmbedder embedder) {
        this.jdbc = jdbc;
        this.embedder = embedder;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            int updated = indexMissing();
            log.info("Mood search index ready ({} dish(es) embedded this start)", updated);
        } catch (RuntimeException e) {
            // Smart search is a bonus feature: never stop the whole app from starting because of it.
            log.error("Could not build the mood search index; smart search will be unavailable", e);
        }
    }

    /** Returns how many dishes were (re)embedded. */
    public int indexMissing() {
        record Row(long id, String name, String details, String tags, String hash, boolean hasVector) {
        }
        var rows = jdbc.sql("SELECT id, name, details, taste_tags, embedded_text_hash, embedding IS NOT NULL AS has_vector FROM menu_items")
                .query((rs, n) -> new Row(rs.getLong("id"), rs.getString("name"), rs.getString("details"),
                        rs.getString("taste_tags"), rs.getString("embedded_text_hash"), rs.getBoolean("has_vector")))
                .list();

        int updated = 0;
        for (Row r : rows) {
            String text = DishText.of(r.name(), r.details(), r.tags());
            String fingerprint = DishText.fingerprint(text);
            if (r.hasVector() && fingerprint.equals(r.hash())) {
                continue; // up to date
            }
            jdbc.sql("UPDATE menu_items SET embedding = CAST(:v AS vector), embedded_text_hash = :h WHERE id = :id")
                    .param("v", VectorFormat.toLiteral(embedder.embed(text)))
                    .param("h", fingerprint)
                    .param("id", r.id())
                    .update();
            updated++;
        }
        return updated;
    }
}
