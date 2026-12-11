package cvb.backend.controller;

import cvb.backend.dto.InvoiceDtos.*;
import cvb.backend.model.InvoiceStatus;
import cvb.backend.model.User;
import cvb.backend.service.InvoiceService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cashier")
public class CashierController {
    private final InvoiceService invoiceService;
    public CashierController(InvoiceService invoiceService) { this.invoiceService = invoiceService; }

    @GetMapping("/tickets")
    public ResponseEntity<?> tickets(@AuthenticationPrincipal User user) {
        if (!isCashier(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(invoiceService.cashierTickets());
    }

    @PostMapping("/invoices")
    public ResponseEntity<?> create(@AuthenticationPrincipal User user, @RequestBody CreateInvoiceRequest request) {
        if (!isCashier(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        if (request == null || request.ticketNumber() == null || request.ticketNumber().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.createInvoice(user, request.ticketNumber().trim()));
    }

    @GetMapping("/invoices")
    public ResponseEntity<?> invoices(@AuthenticationPrincipal User user,
        @RequestParam(required = false) InvoiceStatus status) {
        if (!isCashier(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(invoiceService.allInvoices(status));
    }

    @GetMapping("/invoices/{invoiceNumber}")
    public ResponseEntity<?> invoice(@AuthenticationPrincipal User user, @PathVariable String invoiceNumber) {
        if (!isCashier(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(invoiceService.cashierInvoice(invoiceNumber));
    }

    @PutMapping("/invoices/{invoiceNumber}/pay")
    public ResponseEntity<?> pay(@AuthenticationPrincipal User user, @PathVariable String invoiceNumber) {
        if (!isCashier(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(invoiceService.markPaid(invoiceNumber));
    }

    private static boolean isCashier(User user) {
        return user != null && ("CASHIER".equalsIgnoreCase(user.getRole()) || "SHOP_OWNER".equalsIgnoreCase(user.getRole()));
    }
}
