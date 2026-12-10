package cvb.backend.dto;

import cvb.backend.model.User;
import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {}

    public record SignUpRequest(
        String fullName,
        String phoneNumber,
        String email,
        String password
    ) {}

    public record SignInRequest(
        String email,
        String password
    ) {}

    public record UserResponse(
        Long id,
        String fullName,
        String phoneNumber,
        String email,
        String role,
        Instant createdAt
    ) {
        public static UserResponse from(User user) {
            return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getPhoneNumber(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
            );
        }
    }

    public record AuthResponse(
        String token,
        UserResponse user
    ) {}

    public record ApiError(
        String message
    ) {}
}
