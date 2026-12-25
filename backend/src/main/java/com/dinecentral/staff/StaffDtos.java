package com.dinecentral.staff;

import com.dinecentral.user.User;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** All the small API shapes for Phase 5 in one place. */
public final class StaffDtos {

    private StaffDtos() {
    }

    public record SessionDto(Long id, Instant clockIn, Instant clockOut, long minutes) {
        static SessionDto from(Attendance a, Instant now) {
            return new SessionDto(a.getId(), a.getClockIn(), a.getClockOut(), a.minutes(now));
        }
    }

    public record ClockStatusDto(boolean clockedIn, Instant since, List<SessionDto> recent) {
    }

    public record EmployeeDto(Long id, String email, String fullName, String role, Long branchId, String phone,
                              String jobTitle, LocalDate hiredOn, boolean active, boolean clockedIn) {
        static EmployeeDto from(User u, boolean clockedIn) {
            return new EmployeeDto(u.getId(), u.getEmail(), u.getFullName(), u.getRole().name(), u.getBranchId(),
                    u.getPhone(), u.getJobTitle(), u.getHiredOn(), u.isActive(), clockedIn);
        }
    }

    public record AttendanceRowDto(Long userId, String fullName, String role, Instant clockIn, Instant clockOut, long minutes, boolean open) {
    }

    public record AttendanceReportDto(LocalDate date, Long branchId, List<AttendanceRowDto> rows, long totalMinutes, int stillClockedIn) {
    }

    public record ShiftDto(Long id, Long userId, String fullName, Long branchId, Instant startsAt, Instant endsAt, String note) {
        static ShiftDto from(Shift s, String fullName) {
            return new ShiftDto(s.getId(), s.getUserId(), fullName, s.getBranchId(), s.getStartsAt(), s.getEndsAt(), s.getNote());
        }
    }
}
