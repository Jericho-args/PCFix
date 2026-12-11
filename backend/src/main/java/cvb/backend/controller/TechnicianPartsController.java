package cvb.backend.controller;

import cvb.backend.dto.InventoryDtos.PartResponse;
import cvb.backend.dto.InventoryDtos.TicketPartRequest;
import cvb.backend.dto.InventoryDtos.TicketPartResponse;
import cvb.backend.model.User;
import cvb.backend.service.TechnicianPartsService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/technician")
public class TechnicianPartsController {
    private final TechnicianPartsService service;
    public TechnicianPartsController(TechnicianPartsService service) { this.service = service; }

    @GetMapping("/parts")
    public ResponseEntity<?> parts(@AuthenticationPrincipal User user) {
        if (!isTech(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(service.activeParts());
    }
    @GetMapping("/tickets/{ticketCode}/parts")
    public ResponseEntity<?> ticketParts(@AuthenticationPrincipal User user, @PathVariable String ticketCode) {
        if (!isTech(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(service.ticketParts(user, ticketCode));
    }
    @PostMapping("/tickets/{ticketCode}/parts")
    public ResponseEntity<?> add(@AuthenticationPrincipal User user, @PathVariable String ticketCode, @RequestBody TicketPartRequest request) {
        if (!isTech(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.add(user, ticketCode, request));
    }
    @DeleteMapping("/tickets/{ticketCode}/parts/{useId}")
    public ResponseEntity<?> remove(@AuthenticationPrincipal User user, @PathVariable String ticketCode, @PathVariable Long useId) {
        if (!isTech(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        service.remove(user, ticketCode, useId);
        return ResponseEntity.noContent().build();
    }
    private static boolean isTech(User user) { return user != null && "TECHNICIAN".equalsIgnoreCase(user.getRole()); }
}
