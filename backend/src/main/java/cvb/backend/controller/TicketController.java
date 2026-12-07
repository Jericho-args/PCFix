package cvb.backend.controller;

import cvb.backend.dto.TicketDtos.CreateTicketRequest;
import cvb.backend.dto.TicketDtos.TicketResponse;
import cvb.backend.model.User;
import cvb.backend.service.TicketService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/preview")
    public ResponseEntity<TicketResponse> previewTicket() {
        return ResponseEntity.ok(ticketService.getPreviewTicket());
    }

    @GetMapping
    public ResponseEntity<List<TicketResponse>> myTickets(@AuthenticationPrincipal User user) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(ticketService.getTicketsForUser(user));
    }

    @PostMapping
    public ResponseEntity<TicketResponse> createTicket(
        @AuthenticationPrincipal User user,
        @RequestBody CreateTicketRequest request
    ) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.createTicket(user, request));
    }
}
