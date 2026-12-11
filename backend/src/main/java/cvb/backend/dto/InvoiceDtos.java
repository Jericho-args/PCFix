package cvb.backend.dto;

import cvb.backend.model.Invoice;
import cvb.backend.model.InvoiceItem;
import cvb.backend.model.InvoiceStatus;
import cvb.backend.model.RepairTicket;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class InvoiceDtos {
    private InvoiceDtos() {}

    public record CreateInvoiceRequest(String ticketNumber) {}
    public record InvoiceListItem(String invoiceNumber, String ticketNumber, String customerName,
        String device, BigDecimal total, InvoiceStatus status, Instant issuedAt) {
        public static InvoiceListItem from(Invoice invoice) {
            RepairTicket ticket = invoice.getTicket();
            return new InvoiceListItem(invoice.getInvoiceNumber(), ticket.getTicketCode(),
                ticket.getCustomer() != null ? ticket.getCustomer().getFullName() : null,
                ticket.getDeviceName(), invoice.getTotal(), invoice.getStatus(), invoice.getIssuedAt());
        }
    }
    public record CashierTicket(String ticketNumber, String customerName, String device,
        String issueDescription, BigDecimal laborFee, BigDecimal partsTotal,
        List<InvoiceLine> partsUsed, boolean invoiced) {}
    public record InvoiceLine(String description, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        public static InvoiceLine from(InvoiceItem item) {
            return new InvoiceLine(item.getDescription(), item.getQuantity(), item.getUnitPrice(), item.getLineTotal());
        }
    }
    public record InvoiceDetail(String shopName, String invoiceNumber, Instant issuedAt,
        String customerName, String contactNumber, String ticketNumber, String deviceType,
        String brandModel, String issueDescription, List<InvoiceLine> items,
        BigDecimal subtotal, BigDecimal total, InvoiceStatus status, Instant paidAt) {
        public static InvoiceDetail from(Invoice invoice) {
            RepairTicket ticket = invoice.getTicket();
            List<InvoiceLine> lines = invoice.getItems().stream().map(InvoiceLine::from).toList();
            BigDecimal subtotal = lines.stream().map(InvoiceLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new InvoiceDetail("PCFix", invoice.getInvoiceNumber(), invoice.getIssuedAt(),
                ticket.getCustomer() != null ? ticket.getCustomer().getFullName() : null,
                ticket.getContactNumber(), ticket.getTicketCode(), ticket.getDeviceType(),
                ticket.getBrandModel(), ticket.getIssueDescription(), lines, subtotal,
                invoice.getTotal(), invoice.getStatus(), invoice.getPaidAt());
        }
    }
    public record InvoiceActionResponse(InvoiceDetail invoice, String message) {}
}
