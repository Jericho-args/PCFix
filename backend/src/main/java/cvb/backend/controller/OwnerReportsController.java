package cvb.backend.controller;

import cvb.backend.dto.ReportDtos.OwnerReport;
import cvb.backend.model.User;
import cvb.backend.service.OwnerReportsService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/owner/reports")
public class OwnerReportsController {
    private final OwnerReportsService service;
    public OwnerReportsController(OwnerReportsService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<?> report(@AuthenticationPrincipal User user,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (user == null || !"SHOP_OWNER".equalsIgnoreCase(user.getRole())) {
            return ApiResponses.forbiddenOrUnauthenticated(user);
        }
        return ResponseEntity.ok(service.report(from, to));
    }
}
