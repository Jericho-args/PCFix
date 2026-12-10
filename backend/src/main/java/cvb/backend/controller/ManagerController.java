package cvb.backend.controller;

import cvb.backend.dto.TicketDtos.AssignTechnicianRequest;
import cvb.backend.dto.TicketDtos.ManagerTicketResponse;
import cvb.backend.dto.TicketDtos.TechnicianResponse;
import cvb.backend.model.User;
import cvb.backend.service.TicketService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/manager")
public class ManagerController {
    private final TicketService ticketService;

    public ManagerController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/tickets")
    public ResponseEntity<List<ManagerTicketResponse>> tickets(
        @AuthenticationPrincipal User user,
        @RequestParam(defaultValue = "false") boolean unassigned
    ) {
        if (!canManage(user)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(ticketService.getManagerTickets(unassigned));
    }

    @GetMapping("/technicians")
    public ResponseEntity<List<TechnicianResponse>> technicians(@AuthenticationPrincipal User user) {
        if (!canManage(user)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(ticketService.getTechnicians());
    }

    @PutMapping("/tickets/{ticketCode}/assign")
    public ResponseEntity<ManagerTicketResponse> assign(
        @AuthenticationPrincipal User user,
        @PathVariable String ticketCode,
        @RequestBody AssignTechnicianRequest request
    ) {
        if (!canManage(user)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if (request == null || request.technicianId() == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(ticketService.assignTechnician(ticketCode, request.technicianId()));
    }

    private static boolean canManage(User user) {
        return user != null && ("SHOP_MANAGER".equalsIgnoreCase(user.getRole())
            || "SHOP_OWNER".equalsIgnoreCase(user.getRole()));
    }
}
