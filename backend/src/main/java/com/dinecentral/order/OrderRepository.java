package com.dinecentral.order;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // JOIN FETCH again: branch and lines come back in one query (no N+1 on the history page).
    // "user.id = :userId" is the ownership filter: a user can only ever query their OWN orders.
    @Query("""
            select distinct o from Order o
            join fetch o.branch
            left join fetch o.items
            where o.user.id = :userId
            order by o.createdAt desc
            """)
    List<Order> findAllByUserId(@Param("userId") Long userId);

    @Query("""
            select o from Order o
            join fetch o.branch
            left join fetch o.items
            where o.id = :id and o.user.id = :userId
            """)
    Optional<Order> findByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
