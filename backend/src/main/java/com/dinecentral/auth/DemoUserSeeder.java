package com.dinecentral.auth;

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
    private final PasswordEncoder encoder;
    private final String demoPassword;

    public DemoUserSeeder(UserRepository users, PasswordEncoder encoder,
                          @Value("${app.demo-password}") String demoPassword) {
        this.users = users;
        this.encoder = encoder;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed("manager@dinecentral.local", "Demo Manager", Role.MANAGER);
        seed("staff@dinecentral.local", "Demo Staff", Role.STAFF);
        seed("customer@dinecentral.local", "Demo Customer", Role.CUSTOMER);
    }

    private void seed(String email, String name, Role role) {
        if (!users.existsByEmailIgnoreCase(email)) {
            users.save(new User(email, encoder.encode(demoPassword), name, role));
            log.info("Seeded demo {} account: {}", role, email);
        }
    }
}
