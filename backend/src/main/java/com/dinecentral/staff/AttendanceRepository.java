package com.dinecentral.staff;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByUserIdAndClockOutIsNull(Long userId);

    List<Attendance> findTop10ByUserIdOrderByClockInDesc(Long userId);

    List<Attendance> findByClockOutIsNull();

    /** Sessions that STARTED inside [from, to) at one branch. */
    List<Attendance> findByBranchIdAndClockInGreaterThanEqualAndClockInLessThanOrderByClockInAsc(Long branchId, Instant from, Instant to);
}
