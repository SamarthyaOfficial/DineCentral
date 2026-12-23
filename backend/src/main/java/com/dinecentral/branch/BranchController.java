package com.dinecentral.branch;

import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tiny read-only endpoint. Deliberately thin: there is no business rule yet, so a separate
 * service class would be ceremony. When branches gain logic (Phase 5) we extract a service.
 */
@RestController
@RequestMapping("/api/branches")
public class BranchController {

    private final BranchRepository branches;

    public BranchController(BranchRepository branches) {
        this.branches = branches;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<BranchDto> list() {
        return branches.findAllByOrderByNameAsc().stream().map(BranchDto::from).toList();
    }
}
