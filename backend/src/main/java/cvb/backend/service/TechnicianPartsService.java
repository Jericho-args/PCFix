package cvb.backend.service;

import cvb.backend.dto.InventoryDtos.*;
import cvb.backend.model.*;
import cvb.backend.repository.PartRepository;
import cvb.backend.repository.InvoiceRepository;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.TicketPartRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TechnicianPartsService {
    private final PartRepository parts;
    private final TicketPartRepository uses;
    private final RepairTicketRepository tickets;
    private final InvoiceRepository invoices;
    public TechnicianPartsService(PartRepository parts, TicketPartRepository uses, RepairTicketRepository tickets, InvoiceRepository invoices) {
        this.parts = parts; this.uses = uses; this.tickets = tickets; this.invoices = invoices;
    }

    @Transactional(readOnly = true)
    public List<PartResponse> activeParts() { return parts.findByActiveTrueOrderByNameAsc().stream().map(PartResponse::from).toList(); }
    @Transactional(readOnly = true)
    public List<TicketPartResponse> ticketParts(User technician, String code) {
        requireTicket(technician, code);
        return uses.findByTicketTicketCodeOrderByAddedAtAsc(code).stream().map(TicketPartResponse::from).toList();
    }
    @Transactional
    public TicketPartResponse add(User technician, String code, TicketPartRequest request) {
        if (request == null || request.partId() == null || request.quantity() == null || request.quantity() <= 0) throw badRequest("Choose a part and a positive quantity.");
        RepairTicket ticket = requireTicketForUpdate(technician, code);
        requireUnbilled(ticket);
        Part part = parts.findById(request.partId()).orElseThrow(() -> notFound("Part not found."));
        if (!part.isActive()) throw badRequest("This part is inactive.");
        if (parts.deductIfAvailable(part.getId(), request.quantity()) == 0) throw badRequest("Insufficient stock for this part.");
        TicketPart use = new TicketPart(); use.setTicket(ticket); use.setPart(part); use.setQuantityUsed(request.quantity());
        use.setUnitPriceAtUse(part.getUnitPrice()); use.setAddedBy(technician);
        return TicketPartResponse.from(uses.save(use));
    }
    @Transactional
    public void remove(User technician, String code, Long useId) {
        RepairTicket ticket = requireTicketForUpdate(technician, code);
        requireUnbilled(ticket);
        TicketPart use = uses.findByIdAndTicketTicketCodeForUpdate(useId, code).orElseThrow(() -> notFound("Part use not found."));
        parts.returnStock(use.getPart().getId(), use.getQuantityUsed());
        uses.delete(use);
    }
    private RepairTicket requireTicket(User tech, String code) {
        return tickets.findByTicketCodeAndAssignedTechnicianId(code, tech.getId())
            .orElseThrow(() -> notFound("Assigned repair ticket not found."));
    }
    private RepairTicket requireTicketForUpdate(User tech, String code) {
        return tickets.findByTicketCodeAndAssignedTechnicianIdForUpdate(code, tech.getId())
            .orElseThrow(() -> notFound("Assigned repair ticket not found."));
    }
    private void requireUnbilled(RepairTicket ticket) {
        if (invoices.existsByTicketId(ticket.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Parts are locked because an invoice has been issued for this ticket.");
        }
    }
    private static ResponseStatusException badRequest(String s) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, s); }
    private static ResponseStatusException notFound(String s) { return new ResponseStatusException(HttpStatus.NOT_FOUND, s); }
}
