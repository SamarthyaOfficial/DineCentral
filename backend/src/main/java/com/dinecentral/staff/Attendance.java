package com.dinecentral.staff;

import com.dinecentral.common.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** One work session. clockOut is null while the person is still clocked in. */
@Entity
@Table(name = "attendance")
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "clock_in", nullable = false)
    private Instant clockIn;

    @Column(name = "clock_out")
    private Instant clockOut;

    protected Attendance() {
    }

    public Attendance(Long userId, Long branchId, Instant clockIn) {
        this.userId = userId;
        this.branchId = branchId;
        this.clockIn = clockIn;
    }

    public void close(Instant at) {
        if (!at.isAfter(clockIn)) {
            throw new BusinessRuleException("Clock-out must be after clock-in");
        }
        this.clockOut = at;
    }

    /** Minutes worked; an open session counts up to `now`. */
    public long minutes(Instant now) {
        return WorkedTime.minutes(clockIn, clockOut, now);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getBranchId() { return branchId; }
    public Instant getClockIn() { return clockIn; }
    public Instant getClockOut() { return clockOut; }
    public boolean isOpen() { return clockOut == null; }

}
