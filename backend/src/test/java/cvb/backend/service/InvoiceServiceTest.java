package cvb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cvb.backend.dto.InvoiceDtos.InvoiceDetail;
import cvb.backend.model.*;
import cvb.backend.repository.InvoiceRepository;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.TicketPartRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {
    @Mock InvoiceRepository invoices;
    @Mock RepairTicketRepository tickets;
    @Mock TicketPartRepository ticketParts;
    private InvoiceService service;
    private User cashier;
    private RepairTicket ticket;

    @BeforeEach void setup() {
        service = new InvoiceService(invoices, tickets, ticketParts);
        cashier = new User(); cashier.setId(7L); cashier.setRole("CASHIER");
        User customer = new User(); customer.setId(9L); customer.setFullName("A Customer"); customer.setRole("CUSTOMER");
        ticket = new RepairTicket(); ticket.setId(12L); ticket.setTicketCode("TKT-2001"); ticket.setDeviceName("Laptop");
        ticket.setDeviceType("Laptop"); ticket.setBrandModel("ThinkPad"); ticket.setCustomer(customer);
        ticket.setStage(RepairStage.COMPLETED); ticket.setLaborFee(new BigDecimal("1250.00"));
        lenient().when(tickets.findByTicketCodeForUpdate("TKT-2001")).thenReturn(Optional.of(ticket));
        lenient().when(invoices.existsByTicketId(12L)).thenReturn(false);
        lenient().when(invoices.saveAndFlush(any(Invoice.class))).thenAnswer(call -> {
            Invoice invoice = call.getArgument(0);
            if (invoice.getId() == null) invoice.setId(1L);
            if (invoice.getIssuedAt() == null) invoice.setIssuedAt(java.time.Instant.now());
            return invoice;
        });
        lenient().when(ticketParts.findByTicketTicketCodeOrderByAddedAtAsc("TKT-2001")).thenReturn(java.util.List.of());
    }

    @Test void createsSnapshotInvoiceAndLaborLineWithCorrectTotals() {
        InvoiceDetail detail = service.createInvoice(cashier, "TKT-2001");
        assertThat(detail.invoiceNumber()).isEqualTo("INV-0001");
        assertThat(detail.status()).isEqualTo(InvoiceStatus.UNPAID);
        assertThat(detail.items()).hasSize(1);
        assertThat(detail.items().get(0).lineTotal()).isEqualByComparingTo("1250.00");
        assertThat(detail.subtotal()).isEqualByComparingTo("1250.00");
        assertThat(detail.total()).isEqualByComparingTo("1250.00");
        assertThat(ticket.getStage()).isEqualTo(RepairStage.COMPLETED);
    }

    @Test void rejectsDuplicateWrongStatusAndTicketsWithoutCharges() {
        when(invoices.existsByTicketId(12L)).thenReturn(true);
        assertBadRequest(() -> service.createInvoice(cashier, "TKT-2001"));
        when(invoices.existsByTicketId(12L)).thenReturn(false);
        ticket.setStage(RepairStage.REPAIRING);
        assertBadRequest(() -> service.createInvoice(cashier, "TKT-2001"));
        ticket.setStage(RepairStage.COMPLETED); ticket.setLaborFee(null);
        assertBadRequest(() -> service.createInvoice(cashier, "TKT-2001"));
    }

    @Test void invoiceIncludesPartSnapshotLinesAndAddsThemToTheTotal() {
        Part part = new Part(); part.setId(22L); part.setName("SSD"); part.setUnitPrice(new BigDecimal("1299.00"));
        TicketPart use = new TicketPart(); use.setId(31L); use.setPart(part); use.setQuantityUsed(2);
        use.setUnitPriceAtUse(new BigDecimal("850.00"));
        when(ticketParts.findByTicketTicketCodeOrderByAddedAtAsc("TKT-2001")).thenReturn(java.util.List.of(use));

        InvoiceDetail detail = service.createInvoice(cashier, "TKT-2001");

        assertThat(detail.total()).isEqualByComparingTo("2950.00");
        assertThat(detail.items()).hasSize(2);
        assertThat(detail.items()).anySatisfy(item -> {
            assertThat(item.description()).isEqualTo("SSD");
            assertThat(item.quantity()).isEqualTo(2);
            assertThat(item.unitPrice()).isEqualByComparingTo("850.00");
            assertThat(item.lineTotal()).isEqualByComparingTo("1700.00");
        });
        ArgumentCaptor<Invoice> saved = ArgumentCaptor.forClass(Invoice.class);
        verify(invoices, times(2)).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPartsTotal()).isEqualByComparingTo("1700.00");
    }

    @Test void marksUnpaidInvoicePaidAndRejectsRepeatedPayment() {
        Invoice invoice = new Invoice(); invoice.setId(1L); invoice.setInvoiceNumber("INV-0001");
        invoice.setTicket(ticket); invoice.setIssuedBy(cashier); invoice.setStatus(InvoiceStatus.UNPAID);
        when(invoices.findByInvoiceNumberForUpdate("INV-0001")).thenReturn(Optional.of(invoice));
        when(invoices.save(invoice)).thenReturn(invoice);
        InvoiceDetail paid = service.markPaid("INV-0001");
        assertThat(paid.status()).isEqualTo(InvoiceStatus.PAID);
        assertThat(paid.paidAt()).isNotNull();
        assertBadRequest(() -> service.markPaid("INV-0001"));
    }

    @Test void customerInvoiceLookupIsScopedToCustomerId() {
        when(invoices.findByInvoiceNumberAndTicketCustomerId("INV-0001", 99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.customerInvoice(customer(99L), "INV-0001"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(invoices).findByInvoiceNumberAndTicketCustomerId("INV-0001", 99L);
    }

    private static User customer(long id) { User user = new User(); user.setId(id); user.setRole("CUSTOMER"); return user; }
    private static void assertBadRequest(org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOf(ResponseStatusException.class)
            .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
