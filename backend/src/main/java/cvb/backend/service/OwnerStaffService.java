package cvb.backend.service;

import cvb.backend.dto.OwnerStaffDtos.*;
import cvb.backend.model.User;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OwnerStaffService {
    private static final Set<String> STAFF_ROLES = Set.of("SHOP_MANAGER", "TECHNICIAN", "INVENTORY_STAFF", "CASHIER");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository userRepository;
    private final RepairTicketRepository ticketRepository;
    private final PasswordEncoder passwordEncoder;

    public OwnerStaffService(UserRepository userRepository, RepairTicketRepository ticketRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> listStaff() {
        return userRepository.findByRoleNotIgnoreCaseOrderByFullNameAsc("CUSTOMER").stream().map(StaffResponse::from).toList();
    }

    @Transactional
    public StaffActionResponse createStaff(CreateStaffRequest request) {
        if (request == null) throw badRequest("Request body is required.");
        String name = clean(request.fullName());
        String phone = clean(request.phoneNumber());
        String email = clean(request.email()).toLowerCase(Locale.ROOT);
        String role = normalizeRole(request.role());
        String password = request.password() == null ? "" : request.password();
        if (name.isEmpty() || phone.isEmpty()) throw badRequest("Full name and phone number are required.");
        validateEmail(email);
        validatePassword(password);
        validateRole(role);
        if (userRepository.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        User staff = new User();
        staff.setFullName(name); staff.setPhoneNumber(phone); staff.setEmail(email);
        staff.setRole(role); staff.setPasswordHash(passwordEncoder.encode(password)); staff.setActive(true);
        return new StaffActionResponse(StaffResponse.from(userRepository.save(staff)), null);
    }

    @Transactional
    public StaffActionResponse updateStaff(User owner, Long id, UpdateStaffRequest request) {
        if (request == null) throw badRequest("Request body is required.");
        User staff = getEditableStaff(owner, id);
        String role = normalizeRole(request.role());
        validateRole(role);
        String name = clean(request.fullName());
        String phone = clean(request.phoneNumber());
        if (name.isEmpty() || phone.isEmpty()) throw badRequest("Full name and phone number are required.");
        if (staff.getId().equals(owner.getId()) && !role.equalsIgnoreCase(staff.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot change your own role.");
        }
        boolean technicianWithTickets = "TECHNICIAN".equalsIgnoreCase(staff.getRole())
            && !"TECHNICIAN".equals(role) && ticketRepository.countByAssignedTechnicianId(staff.getId()) > 0;
        staff.setFullName(name); staff.setPhoneNumber(phone); staff.setRole(role);
        String warning = technicianWithTickets ? "This technician has assigned tickets. Their assignments were left unchanged." : null;
        return new StaffActionResponse(StaffResponse.from(userRepository.save(staff)), warning);
    }

    @Transactional
    public StaffActionResponse setActive(User owner, Long id, ActiveRequest request) {
        if (request == null) throw badRequest("Active state is required.");
        User staff = getEditableStaff(owner, id);
        if (staff.getId().equals(owner.getId()) && !request.active()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot disable your own account.");
        }
        boolean technicianWithTickets = "TECHNICIAN".equalsIgnoreCase(staff.getRole()) && !request.active()
            && ticketRepository.countByAssignedTechnicianId(staff.getId()) > 0;
        staff.setActive(request.active());
        String warning = technicianWithTickets ? "This technician has assigned tickets. Their assignments were left unchanged." : null;
        return new StaffActionResponse(StaffResponse.from(userRepository.save(staff)), warning);
    }

    @Transactional
    public void resetPassword(User owner, Long id, PasswordRequest request) {
        User staff = getEditableStaff(owner, id);
        String password = request == null || request.password() == null ? "" : request.password();
        validatePassword(password);
        staff.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(staff);
    }

    private User getEditableStaff(User owner, Long id) {
        User staff = userRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff account not found."));
        if (!STAFF_ROLES.contains(staff.getRole().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customers and other owners cannot be edited here.");
        }
        return staff;
    }

    private static void validateRole(String role) {
        if (!STAFF_ROLES.contains(role)) throw badRequest("Choose a supported staff role.");
    }
    private static String normalizeRole(String role) { return clean(role).toUpperCase(Locale.ROOT); }
    private static void validateEmail(String email) { if (!EMAIL_PATTERN.matcher(email).matches()) throw badRequest("Please enter a valid email address."); }
    private static void validatePassword(String password) { if (password.length() < 8) throw badRequest("Password must be at least 8 characters."); }
    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
