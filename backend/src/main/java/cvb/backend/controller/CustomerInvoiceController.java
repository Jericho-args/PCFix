package cvb.backend.controller;

import cvb.backend.dto.InvoiceDtos.InvoiceDetail;
import cvb.backend.dto.InvoiceDtos.InvoiceListItem;
import cvb.backend.model.User;
import cvb.backend.service.InvoiceService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/invoices")
public class CustomerInvoiceController {
    private final InvoiceService invoiceService;
    public CustomerInvoiceController(InvoiceService invoiceService) { this.invoiceService = invoiceService; }

    @GetMapping
    public ResponseEntity<?> invoices(@AuthenticationPrincipal User user) {
        if (!isCustomer(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(invoiceService.customerInvoices(user));
    }

    @GetMapping("/{invoiceNumber}")
    public ResponseEntity<?> invoice(@AuthenticationPrincipal User user, @PathVariable String invoiceNumber) {
        if (!isCustomer(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(invoiceService.customerInvoice(user, invoiceNumber));
    }

    private static boolean isCustomer(User user) { return user != null && "CUSTOMER".equalsIgnoreCase(user.getRole()); }
}
