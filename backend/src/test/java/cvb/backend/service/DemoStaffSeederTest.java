package cvb.backend.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cvb.backend.model.User;
import cvb.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class DemoStaffSeederTest {
    @Mock UserRepository users;

    @Test void createsOwnerOnlyWhenEnabledAndPasswordIsPresentWithoutOverwritingExistingAccount() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        DemoStaffSeeder enabled = new DemoStaffSeeder(users, encoder, true, "test-seed-password-only");
        when(users.existsByEmailIgnoreCase("owner@pcfix.local")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        enabled.run();

        verify(users).save(argThat(user -> "SHOP_OWNER".equals(user.getRole())
            && encoder.matches("test-seed-password-only", user.getPasswordHash())));
        when(users.existsByEmailIgnoreCase("owner@pcfix.local")).thenReturn(true);
        enabled.run();
        verify(users, times(1)).save(any(User.class));
    }

    @Test void disabledOrMissingPasswordSkipsAndRepositoryFailureDoesNotEscapeStartup() {
        new DemoStaffSeeder(users, new BCryptPasswordEncoder(), false, "unused").run();
        assertThatCode(() -> new DemoStaffSeeder(users, new BCryptPasswordEncoder(), true, " ").run())
            .doesNotThrowAnyException();
        when(users.existsByEmailIgnoreCase("owner@pcfix.local")).thenThrow(new IllegalStateException("test failure"));
        assertThatCode(() -> new DemoStaffSeeder(users, new BCryptPasswordEncoder(), true, "test-seed-password-only").run())
            .doesNotThrowAnyException();
        verify(users, never()).save(any(User.class));
    }
}
