package cvb.backend.service;

import cvb.backend.dto.InvoiceDtos.*;
import cvb.backend.model.*;
import cvb.backend.repository.InvoiceRepository;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.TicketPartRepository;
import org.springframework.beans.factory.annotation.Autowired;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvoiceService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final InvoiceRepository invoiceRepository;
    private final RepairTicketRepository ticketRepository;
    private final TicketPartRepository ticketParts;

    @Autowired
    public InvoiceService(InvoiceRepository invoiceRepository, RepairTicketRepository ticketRepository, TicketPartRepository ticketParts) {
        this.invoiceRepository = invoiceRepository;
        this.ticketRepository = ticketRepository;
        this.ticketParts = ticketParts;
    }

    public InvoiceService(InvoiceRepository invoiceRepository, RepairTicketRepository ticketRepository) {
        this(invoiceRepository, ticketRepository, null);
    }

    @Transactional(readOnly = true)
    public List<CashierTicket> cashierTickets() {
        return ticketRepository.findByStageInOrderByCreatedAtDesc(
            List.of(RepairStage.READY_FOR_PICKUP, RepairStage.COMPLETED)).stream().map(ticket ->
            new CashierTicket(ticket.getTicketCode(), ticket.getCustomer() != null ? ticket.getCustomer().getFullName() : null,
                ticket.getDeviceName(), ticket.getIssueDescription(), money(ticket.getLaborFee()),
                ticketPartsTotal(ticket.getTicketCode()), ticketPartsFor(ticket.getTicketCode()), invoiceRepository.existsByTicketId(ticket.getId()))).toList();
    }

    @Transactional
    public InvoiceDetail createInvoice(User cashier, String ticketNumber) {
        RepairTicket ticket = ticketRepository.findByTicketCodeForUpdate(ticketNumber)
            .orElseThrow(() -> notFound("Repair ticket not found."));
        if (ticket.getStage() != RepairStage.READY_FOR_PICKUP && ticket.getStage() != RepairStage.COMPLETED) {
            throw badRequest("Only ready or completed repairs can be billed.");
        }
        if (invoiceRepository.existsByTicketId(ticket.getId())) throw badRequest("An invoice already exists for this ticket.");
        BigDecimal labor = money(ticket.getLaborFee());
        List<TicketPart> usedParts = ticketParts == null ? List.of() : ticketParts.findByTicketTicketCodeOrderByAddedAtAsc(ticketNumber);
        BigDecimal parts = usedParts.stream().map(use -> use.getUnitPriceAtUse().multiply(BigDecimal.valueOf(use.getQuantityUsed())))
            .reduce(ZERO, BigDecimal::add).setScale(2, java.math.RoundingMode.HALF_UP);
        if (labor.signum() <= 0 && parts.signum() <= 0) throw badRequest("This ticket has no billable labor or parts.");

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("TMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24));
        invoice.setTicket(ticket);
        invoice.setIssuedBy(cashier);
        invoice.setStatus(InvoiceStatus.UNPAID);
        invoice.setLaborFee(labor);
        invoice.setPartsTotal(parts);
        invoice.setTotal(labor.add(parts));
        if (labor.signum() > 0) {
            InvoiceItem laborItem = new InvoiceItem();
            laborItem.setDescription("Repair labor"); laborItem.setQuantity(1);
            laborItem.setUnitPrice(labor); laborItem.setLineTotal(labor);
            invoice.addItem(laborItem);
        }
        for (TicketPart use : usedParts) {
            InvoiceItem item = new InvoiceItem();
            item.setDescription(use.getPart().getName()); item.setQuantity(use.getQuantityUsed());
            item.setUnitPrice(use.getUnitPriceAtUse());
            item.setLineTotal(use.getUnitPriceAtUse().multiply(BigDecimal.valueOf(use.getQuantityUsed())).setScale(2, java.math.RoundingMode.HALF_UP));
            invoice.addItem(item);
        }
        invoiceRepository.saveAndFlush(invoice);
        invoice.setInvoiceNumber(String.format("INV-%04d", invoice.getId()));
        return InvoiceDetail.from(invoiceRepository.saveAndFlush(invoice));
    }

    @Transactional(readOnly = true)
    public List<InvoiceListItem> allInvoices(InvoiceStatus status) {
        List<Invoice> invoices = status == null ? invoiceRepository.findAllByOrderByIssuedAtDesc()
            : invoiceRepository.findByStatusOrderByIssuedAtDesc(status);
        return invoices.stream().map(InvoiceListItem::from).toList();
    }

    @Transactional(readOnly = true)
    public InvoiceDetail cashierInvoice(String invoiceNumber) {
        return invoiceRepository.findByInvoiceNumber(invoiceNumber).map(InvoiceDetail::from)
            .orElseThrow(() -> notFound("Invoice not found."));
    }

    @Transactional
    public InvoiceDetail markPaid(String invoiceNumber) {
        Invoice invoice = invoiceRepository.findByInvoiceNumberForUpdate(invoiceNumber)
            .orElseThrow(() -> notFound("Invoice not found."));
        if (invoice.getStatus() == InvoiceStatus.PAID) throw badRequest("Invoice is already paid.");
        invoice.setStatus(InvoiceStatus.PAID); invoice.setPaidAt(java.time.Instant.now());
        return InvoiceDetail.from(invoiceRepository.save(invoice));
    }

    @Transactional(readOnly = true)
    public List<InvoiceListItem> customerInvoices(User customer) {
        return invoiceRepository.findByTicketCustomerIdOrderByIssuedAtDesc(customer.getId()).stream()
            .map(InvoiceListItem::from).toList();
    }

    @Transactional(readOnly = true)
    public InvoiceDetail customerInvoice(User customer, String invoiceNumber) {
        return invoiceRepository.findByInvoiceNumberAndTicketCustomerId(invoiceNumber, customer.getId())
            .map(InvoiceDetail::from).orElseThrow(() -> notFound("Invoice not found."));
    }

    private static BigDecimal money(BigDecimal amount) { return amount == null ? ZERO : amount.setScale(2, java.math.RoundingMode.HALF_UP); }
    private BigDecimal ticketPartsTotal(String code) {
        if (ticketParts == null) return ZERO;
        return ticketParts.findByTicketTicketCodeOrderByAddedAtAsc(code).stream()
            .map(use -> use.getUnitPriceAtUse().multiply(BigDecimal.valueOf(use.getQuantityUsed())))
            .reduce(ZERO, BigDecimal::add).setScale(2, java.math.RoundingMode.HALF_UP);
    }
    private List<InvoiceLine> ticketPartsFor(String code) {
        if (ticketParts == null) return List.of();
        return ticketParts.findByTicketTicketCodeOrderByAddedAtAsc(code).stream().map(use ->
            new InvoiceLine(use.getPart().getName(), use.getQuantityUsed(), use.getUnitPriceAtUse(),
                use.getUnitPriceAtUse().multiply(BigDecimal.valueOf(use.getQuantityUsed())).setScale(2, java.math.RoundingMode.HALF_UP))).toList();
    }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
