package cvb.backend.config;

import cvb.backend.model.User;
import cvb.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DemoStaffSeeder implements CommandLineRunner {
    private static final Logger logger = LoggerFactory.getLogger(DemoStaffSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final String sharedPassword;

    public DemoStaffSeeder(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        @Value("${pcfix.seed-demo-staff:false}") boolean enabled,
        @Value("${SEED_STAFF_PASSWORD:}") String sharedPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.sharedPassword = sharedPassword;
    }

    @Override
    public void run(String... args) {
        if (!enabled) return;
        if (sharedPassword.isBlank()) {
            logger.warn("Demo staff seeding enabled, but SEED_STAFF_PASSWORD is missing; skipping staff accounts.");
            return;
        }

        try {
            seed("owner@pcfix.local", "Demo Shop Owner", "SHOP_OWNER");
        } catch (RuntimeException exception) {
            logger.warn("Demo staff seeding failed; continuing startup ({}).", exception.getClass().getSimpleName());
        }
    }

    private void seed(String email, String name, String role) {
        if (userRepository.existsByEmailIgnoreCase(email)) return;
        User user = new User();
        user.setFullName(name);
        user.setPhoneNumber("0000000000");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(sharedPassword));
        user.setRole(role);
        userRepository.save(user);
        logger.info("Created demo staff account for role {}.", role);
    }
}
