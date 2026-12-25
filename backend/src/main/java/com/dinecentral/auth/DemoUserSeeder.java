package com.dinecentral.auth;

import com.dinecentral.branch.BranchRepository;
import com.dinecentral.user.Role;
import com.dinecentral.user.User;
import com.dinecentral.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * DEV CONVENIENCE: creates one staff and one manager account on startup so you can try the
 * role-protected features. Why not in a SQL migration? The password must be hashed with the
 * same BCrypt the app uses, and migrations shouldn't contain real credentials.
 * Turn it off in any real deployment with APP_SEED_DEMO_USERS=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo-users", havingValue = "true")
public class DemoUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserSeeder.class);

    private final UserRepository users;
    private final BranchRepository branches;
    private final PasswordEncoder encoder;
    private final String demoPassword;

    public DemoUserSeeder(UserRepository users, BranchRepository branches, PasswordEncoder encoder,
                          @Value("${app.demo-password}") String demoPassword) {
        this.users = users;
        this.branches = branches;
        this.encoder = encoder;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        // Employees work at the first branch (alphabetically: Downtown). The manager oversees all.
        Long downtown = branches.findAllByOrderByNameAsc().stream().findFirst().map(b -> b.getId()).orElse(null);
        seed("manager@dinecentral.local", "Jordan Lee", Role.MANAGER, null);
        seed("kitchen@dinecentral.local", "Sam Kumar", Role.KITCHEN, downtown);
        seed("staff@dinecentral.local", "Priya Nair", Role.STAFF, downtown);
        seed("rider@dinecentral.local", "Ravi Singh", Role.RIDER, downtown);
        seed("customer@dinecentral.local", "Alex Carter", Role.CUSTOMER, null);
    }

    private void seed(String email, String name, Role role, Long branchId) {
        if (!users.existsByEmailIgnoreCase(email)) {
            users.save(new User(email, encoder.encode(demoPassword), name, role, branchId));
            log.info("Seeded demo {} account: {}", role, email);
            return;
        }
        // Accounts seeded by an earlier version were literally called "Demo ...": give them the current name.
        users.findByEmailIgnoreCase(email).filter(u -> u.getFullName().startsWith("Demo ")).ifPresent(u -> {
            u.rename(name);
            users.save(u);
        });
    }
}
