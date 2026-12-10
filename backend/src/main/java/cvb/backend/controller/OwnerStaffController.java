package cvb.backend.controller;

import cvb.backend.dto.OwnerStaffDtos.*;
import cvb.backend.model.User;
import cvb.backend.service.OwnerStaffService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/owner/staff")
public class OwnerStaffController {
    private final OwnerStaffService staffService;

    public OwnerStaffController(OwnerStaffService staffService) { this.staffService = staffService; }

    @GetMapping
    public ResponseEntity<List<StaffResponse>> list(@AuthenticationPrincipal User owner) {
        if (!isOwner(owner)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(staffService.listStaff());
    }

    @PostMapping
    public ResponseEntity<StaffActionResponse> create(@AuthenticationPrincipal User owner, @RequestBody CreateStaffRequest request) {
        if (!isOwner(owner)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.status(HttpStatus.CREATED).body(staffService.createStaff(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StaffActionResponse> update(@AuthenticationPrincipal User owner, @PathVariable Long id, @RequestBody UpdateStaffRequest request) {
        if (!isOwner(owner)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(staffService.updateStaff(owner, id, request));
    }

    @PutMapping("/{id}/active")
    public ResponseEntity<StaffActionResponse> active(@AuthenticationPrincipal User owner, @PathVariable Long id, @RequestBody ActiveRequest request) {
        if (!isOwner(owner)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(staffService.setActive(owner, id, request));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> resetPassword(@AuthenticationPrincipal User owner, @PathVariable Long id, @RequestBody PasswordRequest request) {
        if (!isOwner(owner)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        staffService.resetPassword(owner, id, request);
        return ResponseEntity.noContent().build();
    }

    private static boolean isOwner(User user) { return user != null && "SHOP_OWNER".equalsIgnoreCase(user.getRole()); }
}
