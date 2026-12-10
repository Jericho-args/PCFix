package cvb.backend.controller;

import cvb.backend.dto.TicketDtos.TechnicianTicketResponse;
import cvb.backend.dto.TicketDtos.UpdateLaborFeeRequest;
import cvb.backend.dto.TicketDtos.UpdateTechnicianStatusRequest;
import cvb.backend.model.User;
import cvb.backend.service.TicketService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/technician/tickets")
public class TechnicianController {
    private final TicketService ticketService;

    public TechnicianController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public ResponseEntity<List<TechnicianTicketResponse>> assignedTickets(@AuthenticationPrincipal User user) {
        if (!isTechnician(user)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(ticketService.getTicketsForTechnician(user));
    }

    @PutMapping("/{ticketCode}/status")
    public ResponseEntity<TechnicianTicketResponse> updateStatus(
        @AuthenticationPrincipal User user,
        @PathVariable String ticketCode,
        @RequestBody UpdateTechnicianStatusRequest request
    ) {
        if (!isTechnician(user)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(ticketService.updateTechnicianStatus(user, ticketCode, request));
    }

    @PutMapping("/{ticketCode}/labor-fee")
    public ResponseEntity<TechnicianTicketResponse> updateLaborFee(
        @AuthenticationPrincipal User user,
        @PathVariable String ticketCode,
        @RequestBody UpdateLaborFeeRequest request
    ) {
        if (!isTechnician(user)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(ticketService.updateTechnicianLaborFee(user, ticketCode, request));
    }

    private static boolean isTechnician(User user) {
        return user != null && "TECHNICIAN".equalsIgnoreCase(user.getRole());
    }
}
