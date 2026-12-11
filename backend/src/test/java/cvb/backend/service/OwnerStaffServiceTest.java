package cvb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cvb.backend.dto.OwnerStaffDtos.*;
import cvb.backend.model.User;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class OwnerStaffServiceTest {
    @Mock UserRepository users;
    @Mock RepairTicketRepository tickets;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private OwnerStaffService service;
    private User owner;

    @BeforeEach void setup() {
        service = new OwnerStaffService(users, tickets, encoder);
        owner = new User(); owner.setId(1L); owner.setRole("SHOP_OWNER"); owner.setActive(true);
    }

    @Test void createStaffHashesPasswordAndReturnsNoPassword() {
        when(users.existsByEmailIgnoreCase("tech@example.com")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(call -> { User user = call.getArgument(0); user.setId(2L); return user; });
        StaffActionResponse response = service.createStaff(new CreateStaffRequest("Tech", "123", "Tech@Example.com", "TECHNICIAN", "password8"));
        assertThat(response.staff().role()).isEqualTo("TECHNICIAN");
        assertThat(response.staff().active()).isTrue();
        assertThat(response.toString()).doesNotContain("password8", "passwordHash");
        verify(users).save(argThat(user -> encoder.matches("password8", user.getPasswordHash())));
    }

    @Test void rejectsDuplicateEmailShortPasswordAndOwnerRole() {
        when(users.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.createStaff(new CreateStaffRequest("A", "1", "dup@example.com", "CASHIER", "password8")))
            .isInstanceOf(ResponseStatusException.class).satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThatThrownBy(() -> service.createStaff(new CreateStaffRequest("A", "1", "a@example.com", "CASHIER", "short"))).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.createStaff(new CreateStaffRequest("A", "1", "a@example.com", "SHOP_OWNER", "password8"))).isInstanceOf(ResponseStatusException.class);
    }

    @Test void disableIsSoftAndCannotDisableOwner() {
        User tech = new User(); tech.setId(2L); tech.setRole("TECHNICIAN"); tech.setActive(true);
        when(users.findById(2L)).thenReturn(Optional.of(tech)); when(users.save(tech)).thenReturn(tech);
        StaffActionResponse result = service.setActive(owner, 2L, new ActiveRequest(false));
        assertThat(result.staff().active()).isFalse(); verify(users, never()).delete(any());

        when(users.findById(1L)).thenReturn(Optional.of(owner));
        assertThatThrownBy(() -> service.setActive(owner, 1L, new ActiveRequest(false)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test void ownerCannotDemoteTheirOwnAccount() {
        when(users.findById(1L)).thenReturn(Optional.of(owner));
        assertThatThrownBy(() -> service.updateStaff(owner, 1L, new UpdateStaffRequest("Owner", "123", "SHOP_MANAGER")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(users, never()).save(owner);
    }
}
