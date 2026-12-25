package com.dinecentral.workspace;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.user.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

/**
 * Placeholder "overview" endpoints, one per role-locked area. They prove that the SERVER
 * enforces who may enter each area (SecurityConfig lists the rules). Real kitchen, counter and
 * manager features replace these in later phases, behind the same locked addresses.
 */
@RestController
@RequestMapping("/api")
public class WorkspaceController {

    public record Overview(String area, String message, Long branchId) {
    }

    private final UserRepository users;

    public WorkspaceController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/kitchen/overview")
    public Overview kitchen(@AuthenticationPrincipal AuthUser me) {
        return overview("kitchen", "Kitchen display coming in Phase 4", me);
    }

    @GetMapping("/counter/overview")
    public Overview counter(@AuthenticationPrincipal AuthUser me) {
        return overview("counter", "Counter screen coming in Phase 4", me);
    }

    @GetMapping("/manager/overview")
    public Overview manager(@AuthenticationPrincipal AuthUser me) {
        return overview("manager", "Manager dashboard coming in Phase 6", me);
    }

    private Overview overview(String area, String message, AuthUser me) {
        Long branchId = users.findById(me.id()).orElseThrow(() -> new NotFoundException("User not found")).getBranchId();
        return new Overview(area, message, branchId);
    }
}
