package com.dinecentral.order;

import java.util.Collection;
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

    /** The kitchen/counter queue: one branch, certain statuses, paid since `since`, oldest first. */
    @Query("""
            select distinct o from Order o
            join fetch o.branch
            left join fetch o.items
            where o.branch.id = :branchId and o.status in :statuses and o.paidAt >= :since
            order by o.paidAt asc, o.id asc
            """)
    List<Order> findByBranchAndStatuses(@Param("branchId") Long branchId, @Param("statuses") Collection<OrderStatus> statuses,
                                        @Param("since") java.time.Instant since);

    /** Every order of the restaurant, newest first, optionally for one branch and/or one status (manager history). */
    @Query(value = """
            select o from Order o join fetch o.branch join fetch o.user
            where (:branchId is null or o.branch.id = :branchId) and (:status is null or o.status = :status)
            order by o.createdAt desc, o.id desc
            """,
            countQuery = """
            select count(o) from Order o
            where (:branchId is null or o.branch.id = :branchId) and (:status is null or o.status = :status)
            """)
    org.springframework.data.domain.Page<Order> history(@Param("branchId") Long branchId, @Param("status") OrderStatus status,
                                                        org.springframework.data.domain.Pageable page);

    @Query("select o from Order o join fetch o.branch left join fetch o.items where o.id = :id")
    Optional<Order> findWithDetailsById(@Param("id") Long id);

    @Query("""
            select o from Order o
            join fetch o.branch
            left join fetch o.items
            where o.id = :id and o.user.id = :userId
            """)
    Optional<Order> findByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
