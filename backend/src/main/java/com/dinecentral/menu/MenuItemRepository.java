package com.dinecentral.menu;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    /**
     * One custom query, written in JPQL (SQL-like, but over entities instead of tables).
     *
     * JOIN FETCH loads each item's category in the SAME SQL statement. Without it, rendering
     * 36 items would trigger 1 + up to 36 queries (the N+1 problem).
     *
     * Parameters are bound, never string-concatenated, so this is safe from SQL injection.
     * We pass "" (not null) for "no filter": comparing a null parameter in Postgres can fail
     * type inference, so the service normalizes empty values for us.
     */
    @Query("""
            select m from MenuItem m join fetch m.category c
            where m.available = true
              and (:slug = '' or c.slug = :slug)
              and (:q = '' or lower(m.name) like concat('%', lower(:q), '%')
                           or lower(m.description) like concat('%', lower(:q), '%'))
            order by c.sortOrder, m.name
            """)
    List<MenuItem> search(@Param("slug") String slug, @Param("q") String q);

    @Query("select m from MenuItem m join fetch m.category where m.id = :id")
    Optional<MenuItem> findByIdWithCategory(@Param("id") Long id);
}
