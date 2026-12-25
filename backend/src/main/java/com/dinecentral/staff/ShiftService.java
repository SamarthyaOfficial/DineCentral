package com.dinecentral.staff;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.common.BadRequestException;
import com.dinecentral.common.ConflictException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.staff.StaffDtos.AttendanceReportDto;
import com.dinecentral.staff.StaffDtos.AttendanceRowDto;
import com.dinecentral.staff.StaffDtos.ShiftDto;
import com.dinecentral.staff.StaffRequests.CreateShift;
import com.dinecentral.user.User;
import com.dinecentral.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Planned shifts and the attendance report. Times are stored in UTC; days are UTC days. */
@Service
public class ShiftService {

    private final ShiftRepository shifts;
    private final AttendanceRepository attendance;
    private final UserRepository users;
    private final Clock clock;

    public ShiftService(ShiftRepository shifts, AttendanceRepository attendance, UserRepository users, Clock clock) {
        this.shifts = shifts;
        this.attendance = attendance;
        this.users = users;
        this.clock = clock;
    }

    @Transactional
    public ShiftDto create(AuthUser manager, CreateShift req) {
        if (!req.endsAt().isAfter(req.startsAt())) {
            throw new BadRequestException("A shift must end after it starts");
        }
        User employee = users.findById(req.userId())
                .filter(u -> u.isActive() && u.getBranchId() != null && EmployeeService.EMPLOYEE_ROLES.contains(u.getRole()))
                .orElseThrow(() -> new NotFoundException("Employee " + req.userId() + " not found"));
        if (shifts.existsByUserIdAndStartsAtLessThanAndEndsAtGreaterThan(employee.getId(), req.endsAt(), req.startsAt())) {
            throw new ConflictException("That overlaps another shift for the same person");
        }
        Shift saved = shifts.save(new Shift(employee.getId(), employee.getBranchId(), req.startsAt(), req.endsAt(), req.note(), manager.id()));
        return ShiftDto.from(saved, employee.getFullName());
    }

    @Transactional(readOnly = true)
    public List<ShiftDto> list(Long branchId, LocalDate from, LocalDate to) {
        Instant start = from.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant end = to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        List<Shift> found = shifts.findByBranchIdAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAtAsc(branchId, start, end);
        Map<Long, User> byId = usersById(found.stream().map(Shift::getUserId).toList());
        return found.stream().map(s -> ShiftDto.from(s, byId.get(s.getUserId()).getFullName())).toList();
    }

    @Transactional
    public void delete(Long id) {
        if (!shifts.existsById(id)) {
            throw new NotFoundException("Shift " + id + " not found");
        }
        shifts.deleteById(id);
    }

    /** Who worked at this branch on this day, how long, and who is still clocked in. */
    @Transactional(readOnly = true)
    public AttendanceReportDto report(Long branchId, LocalDate date) {
        Instant now = Instant.now(clock);
        Instant start = date.atStartOfDay().toInstant(ZoneOffset.UTC);
        List<Attendance> sessions = attendance.findByBranchIdAndClockInGreaterThanEqualAndClockInLessThanOrderByClockInAsc(
                branchId, start, start.plusSeconds(86_400));
        Map<Long, User> byId = usersById(sessions.stream().map(Attendance::getUserId).toList());
        List<AttendanceRowDto> rows = sessions.stream().map(a -> {
            User u = byId.get(a.getUserId());
            return new AttendanceRowDto(u.getId(), u.getFullName(), u.getRole().name(), a.getClockIn(), a.getClockOut(), a.minutes(now), a.isOpen());
        }).toList();
        return new AttendanceReportDto(date, branchId, rows,
                rows.stream().mapToLong(AttendanceRowDto::minutes).sum(),
                (int) rows.stream().filter(AttendanceRowDto::open).count());
    }

    private Map<Long, User> usersById(List<Long> ids) {
        return users.findAllById(ids.stream().distinct().toList()).stream().collect(Collectors.toMap(User::getId, Function.identity()));
    }
}
