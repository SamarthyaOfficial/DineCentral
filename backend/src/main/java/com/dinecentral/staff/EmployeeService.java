package com.dinecentral.staff;

import com.dinecentral.branch.BranchRepository;
import com.dinecentral.common.BadRequestException;
import com.dinecentral.common.ConflictException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.staff.StaffDtos.EmployeeDto;
import com.dinecentral.staff.StaffRequests.CreateEmployee;
import com.dinecentral.staff.StaffRequests.UpdateEmployee;
import com.dinecentral.user.Role;
import com.dinecentral.user.User;
import com.dinecentral.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Managers create and look after employee accounts. Customers are never listed or edited here. */
@Service
public class EmployeeService {

    /** The only roles a manager can hand out: managers and customers are not created through this screen. */
    static final Set<Role> EMPLOYEE_ROLES = EnumSet.of(Role.KITCHEN, Role.STAFF, Role.RIDER);

    private final UserRepository users;
    private final BranchRepository branches;
    private final AttendanceRepository attendance;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public EmployeeService(UserRepository users, BranchRepository branches, AttendanceRepository attendance,
                           PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.branches = branches;
        this.attendance = attendance;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> list(Long branchId) {
        Set<Long> clockedIn = attendance.findByClockOutIsNull().stream().map(Attendance::getUserId).collect(Collectors.toSet());
        return users.findByRoleInOrderByFullNameAsc(EMPLOYEE_ROLES).stream()
                .filter(u -> branchId == null || branchId.equals(u.getBranchId()))
                .map(u -> EmployeeDto.from(u, clockedIn.contains(u.getId())))
                .toList();
    }

    @Transactional
    public EmployeeDto create(CreateEmployee req) {
        Role role = parseEmployeeRole(req.role());
        if (!branches.existsById(req.branchId())) {
            throw new NotFoundException("Branch " + req.branchId() + " not found");
        }
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(email, encoder.encode(req.password()), req.fullName().trim(), role, req.branchId());
        user.setProfile(blankToNull(req.phone()), blankToNull(req.jobTitle()), LocalDate.now(clock.withZone(ZoneOffset.UTC)));
        return EmployeeDto.from(users.save(user), false);
    }

    @Transactional
    public EmployeeDto update(Long id, UpdateEmployee req) {
        User user = users.findById(id).filter(u -> EMPLOYEE_ROLES.contains(u.getRole()))
                .orElseThrow(() -> new NotFoundException("Employee " + id + " not found"));
        if (req.branchId() != null) {
            if (!branches.existsById(req.branchId())) {
                throw new NotFoundException("Branch " + req.branchId() + " not found");
            }
            user.moveToBranch(req.branchId());
        }
        user.setProfile(
                req.phone() != null ? blankToNull(req.phone()) : user.getPhone(),
                req.jobTitle() != null ? blankToNull(req.jobTitle()) : user.getJobTitle(),
                user.getHiredOn());
        if (req.active() != null) {
            user.setActive(req.active());
            if (!req.active()) {
                // someone who has left must not stay "clocked in" forever
                attendance.findByUserIdAndClockOutIsNull(id).ifPresent(a -> a.close(Instant.now(clock)));
            }
        }
        boolean in = attendance.findByUserIdAndClockOutIsNull(id).isPresent();
        return EmployeeDto.from(user, in);
    }

    private static Role parseEmployeeRole(String raw) {
        try {
            Role role = Role.valueOf(raw.trim().toUpperCase());
            if (EMPLOYEE_ROLES.contains(role)) {
                return role;
            }
        } catch (IllegalArgumentException ignored) {
            // falls through to the error below
        }
        throw new BadRequestException("role must be KITCHEN or STAFF");
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
