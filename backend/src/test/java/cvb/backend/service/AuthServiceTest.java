package cvb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import cvb.backend.dto.AuthDtos.AuthResponse;
import cvb.backend.dto.AuthDtos.SignInRequest;
import cvb.backend.dto.AuthDtos.SignUpRequest;
import cvb.backend.model.User;
import cvb.backend.repository.UserRepository;
import cvb.backend.security.TokenService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final TokenService tokenService = new TokenService("unit-test-token-key-for-tests-only-32");

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, tokenService);
    }

    @Test
    void signUpSavesUserWithHashedPasswordAndReturnsToken() {
        when(userRepository.existsByEmailIgnoreCase("alex@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(10L);
            return user;
        });

        AuthResponse response = authService.signUp(
            new SignUpRequest("Alex Rivera", "09171234567", "Alex@Example.com ", "secret123")
        );

        assertThat(response.user().id()).isEqualTo(10L);
        assertThat(response.user().email()).isEqualTo("alex@example.com");
        assertThat(response.user().fullName()).isEqualTo("Alex Rivera");
        assertThat(response.user().phoneNumber()).isEqualTo("09171234567");
        assertThat(response.user().role()).isEqualTo("CUSTOMER");
        assertThat(userRepository.findByEmailIgnoreCase("alex@example.com")).isEmpty();
        assertThat(response.toString()).doesNotContain("secret123", "passwordHash");
        assertThat(tokenService.verifyAndExtractUserId(response.token())).contains(10L);
    }

    @Test
    void signUpRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("alex@example.com")).thenReturn(true);

        assertThatThrownBy(() ->
            authService.signUp(new SignUpRequest("Alex", "0917", "alex@example.com", "secret123"))
        )
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void signInVerifiesPasswordAndReturnsToken() {
        User existing = new User();
        existing.setId(7L);
        existing.setFullName("Alex Rivera");
        existing.setPhoneNumber("09171234567");
        existing.setEmail("alex@example.com");
        existing.setPasswordHash(passwordEncoder.encode("secret123"));
        existing.setRole("CUSTOMER");

        when(userRepository.findByEmailIgnoreCase("alex@example.com")).thenReturn(Optional.of(existing));

        AuthResponse response = authService.signIn(new SignInRequest("alex@example.com", "secret123"));

        assertThat(response.user().id()).isEqualTo(7L);
        assertThat(response.user().role()).isEqualTo("CUSTOMER");
        assertThat(response.toString()).doesNotContain("secret123", "passwordHash");
        assertThat(tokenService.verifyAndExtractUserId(response.token())).contains(7L);
    }

    @Test
    void signInRejectsWrongPassword() {
        User existing = new User();
        existing.setId(7L);
        existing.setEmail("alex@example.com");
        existing.setPasswordHash(passwordEncoder.encode("secret123"));

        when(userRepository.findByEmailIgnoreCase("alex@example.com")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() ->
            authService.signIn(new SignInRequest("alex@example.com", "wrong-pass"))
        )
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                assertThat(((ResponseStatusException) ex).getReason()).contains("Invalid email or password");
            });
    }

    @Test
    void signInRejectsDisabledAccount() {
        User existing = new User();
        existing.setId(9L);
        existing.setEmail("disabled@example.com");
        existing.setPasswordHash(passwordEncoder.encode("secret123"));
        existing.setActive(false);
        when(userRepository.findByEmailIgnoreCase("disabled@example.com")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.signIn(new SignInRequest("disabled@example.com", "secret123")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(((ResponseStatusException) ex).getReason()).contains("disabled");
            });
    }
}
