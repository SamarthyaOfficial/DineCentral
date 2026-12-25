package com.dinecentral.staff;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.common.ConflictException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.staff.StaffDtos.ClockStatusDto;
import com.dinecentral.staff.StaffDtos.ShiftDto;
import com.dinecentral.staff.StaffDtos.SessionDto;
import com.dinecentral.user.User;
import com.dinecentral.user.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The employee's own time clock and shifts. Everything is about THE LOGGED-IN PERSON only. */
@Service
public class TimeClockService {

    private final AttendanceRepository attendance;
    private final ShiftRepository shifts;
    private final UserRepository users;
    private final Clock clock;

    public TimeClockService(AttendanceRepository attendance, ShiftRepository shifts, UserRepository users, Clock clock) {
        this.attendance = attendance;
        this.shifts = shifts;
        this.users = users;
        this.clock = clock;
    }

    @Transactional
    public ClockStatusDto clockIn(AuthUser me) {
        User user = employee(me);
        if (attendance.findByUserIdAndClockOutIsNull(user.getId()).isPresent()) {
            throw new ConflictException("You are already clocked in");
        }
        // Even if two requests slip past the check above at the same instant, the database's
        // "one open session per person" index rejects the second one (see V10).
        attendance.save(new Attendance(user.getId(), user.getBranchId(), Instant.now(clock)));
        return status(me);
    }

    @Transactional
    public ClockStatusDto clockOut(AuthUser me) {
        User user = employee(me);
        Attendance open = attendance.findByUserIdAndClockOutIsNull(user.getId())
                .orElseThrow(() -> new ConflictException("You are not clocked in"));
        open.close(Instant.now(clock));
        return status(me);
    }

    @Transactional(readOnly = true)
    public ClockStatusDto status(AuthUser me) {
        Instant now = Instant.now(clock);
        Long userId = employee(me).getId();
        var open = attendance.findByUserIdAndClockOutIsNull(userId);
        List<SessionDto> recent = attendance.findTop10ByUserIdOrderByClockInDesc(userId).stream().map(a -> SessionDto.from(a, now)).toList();
        return new ClockStatusDto(open.isPresent(), open.map(Attendance::getClockIn).orElse(null), recent);
    }

    /** Planned shifts that have not finished yet, soonest first (next 14 days). */
    @Transactional(readOnly = true)
    public List<ShiftDto> myUpcomingShifts(AuthUser me) {
        User user = employee(me);
        Instant now = Instant.now(clock);
        return shifts.findByUserIdAndEndsAtAfterOrderByStartsAtAsc(user.getId(), now).stream()
                .filter(s -> s.getStartsAt().isBefore(now.plus(Duration.ofDays(14))))
                .map(s -> ShiftDto.from(s, user.getFullName()))
                .toList();
    }

    private User employee(AuthUser me) {
        User user = users.findById(me.id()).orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getBranchId() == null) {
            throw new BusinessRuleException("Only employees who belong to a branch have a time clock");
        }
        return user;
    }
}
