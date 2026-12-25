package com.dinecentral.staff;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    List<Shift> findByUserIdAndEndsAtAfterOrderByStartsAtAsc(Long userId, Instant after);

    List<Shift> findByBranchIdAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAtAsc(Long branchId, Instant from, Instant to);

    /** Does this person already have a shift overlapping [start, end)? (Two ranges overlap if each starts before the other ends.) */
    boolean existsByUserIdAndStartsAtLessThanAndEndsAtGreaterThan(Long userId, Instant end, Instant start);
}
