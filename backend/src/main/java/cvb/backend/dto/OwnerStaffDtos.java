package cvb.backend.dto;

import cvb.backend.model.User;
import java.time.Instant;

public final class OwnerStaffDtos {
    private OwnerStaffDtos() {}

    public record CreateStaffRequest(String fullName, String phoneNumber, String email, String role, String password) {}
    public record UpdateStaffRequest(String fullName, String phoneNumber, String role) {}
    public record ActiveRequest(boolean active) {}
    public record PasswordRequest(String password) {}
    public record StaffResponse(Long id, String fullName, String email, String phoneNumber, String role, boolean active, Instant createdAt) {
        public static StaffResponse from(User user) {
            return new StaffResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhoneNumber(), user.getRole(), user.isActive(), user.getCreatedAt());
        }
    }
    public record StaffActionResponse(StaffResponse staff, String warning) {}
}
