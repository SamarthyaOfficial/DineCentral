package com.dinecentral.staff;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.staff.StaffDtos.AttendanceReportDto;
import com.dinecentral.staff.StaffDtos.ClockStatusDto;
import com.dinecentral.staff.StaffDtos.EmployeeDto;
import com.dinecentral.staff.StaffDtos.ShiftDto;
import com.dinecentral.staff.StaffRequests.CreateEmployee;
import com.dinecentral.staff.StaffRequests.CreateShift;
import com.dinecentral.staff.StaffRequests.UpdateEmployee;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Two groups of addresses:
 *  /api/me/...      kitchen + counter staff, about THEMSELVES (time clock, own shifts)
 *  /api/manager/... managers only (employees, shifts, attendance report)
 * Who may enter each group is set in SecurityConfig.
 */
@RestController
@RequestMapping("/api")
public class StaffController {

    private final TimeClockService clockService;
    private final EmployeeService employees;
    private final ShiftService shifts;
    private final Clock clock;

    public StaffController(TimeClockService clockService, EmployeeService employees, ShiftService shifts, Clock clock) {
        this.clockService = clockService;
        this.employees = employees;
        this.shifts = shifts;
        this.clock = clock;
    }

    // ---- my own time clock ----
    @GetMapping("/me/clock")
    public ClockStatusDto myClock(@AuthenticationPrincipal AuthUser me) {
        return clockService.status(me);
    }

    @PostMapping("/me/clock/in")
    public ClockStatusDto clockIn(@AuthenticationPrincipal AuthUser me) {
        return clockService.clockIn(me);
    }

    @PostMapping("/me/clock/out")
    public ClockStatusDto clockOut(@AuthenticationPrincipal AuthUser me) {
        return clockService.clockOut(me);
    }

    @GetMapping("/me/shifts")
    public List<ShiftDto> myShifts(@AuthenticationPrincipal AuthUser me) {
        return clockService.myUpcomingShifts(me);
    }

    // ---- manager: employees ----
    @GetMapping("/manager/employees")
    public List<EmployeeDto> listEmployees(@RequestParam(required = false) Long branchId) {
        return employees.list(branchId);
    }

    @PostMapping("/manager/employees")
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeDto createEmployee(@Valid @RequestBody CreateEmployee body) {
        return employees.create(body);
    }

    @PatchMapping("/manager/employees/{id}")
    public EmployeeDto updateEmployee(@PathVariable Long id, @Valid @RequestBody UpdateEmployee body) {
        return employees.update(id, body);
    }

    // ---- manager: shifts and attendance ----
    @GetMapping("/manager/shifts")
    public List<ShiftDto> listShifts(@RequestParam Long branchId,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate start = from != null ? from : today();
        return shifts.list(branchId, start, to != null ? to : start.plusDays(6));
    }

    @PostMapping("/manager/shifts")
    @ResponseStatus(HttpStatus.CREATED)
    public ShiftDto createShift(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody CreateShift body) {
        return shifts.create(me, body);
    }

    @DeleteMapping("/manager/shifts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteShift(@PathVariable Long id) {
        shifts.delete(id);
    }

    @GetMapping("/manager/attendance")
    public AttendanceReportDto attendance(@RequestParam Long branchId,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return shifts.report(branchId, date != null ? date : today());
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(ZoneOffset.UTC));
    }
}
