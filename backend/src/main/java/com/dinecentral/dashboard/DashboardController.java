package com.dinecentral.dashboard;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/manager/dashboard?branchId=2&days=7 (managers only; branchId optional = all branches). */
@RestController
@RequestMapping("/api/manager")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public DashboardDto dashboard(@RequestParam(required = false) Long branchId, @RequestParam(defaultValue = "7") int days) {
        return service.dashboard(branchId, days);
    }
}
