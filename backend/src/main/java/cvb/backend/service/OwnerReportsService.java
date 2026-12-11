package cvb.backend.service;

import cvb.backend.dto.ReportDtos.*;
import cvb.backend.model.RepairStage;
import cvb.backend.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OwnerReportsService {
    private final RepairTicketRepository tickets;
    private final InvoiceRepository invoices;
    private final TicketPartRepository ticketParts;
    private final PartRepository parts;
    private final UserRepository users;
    public OwnerReportsService(RepairTicketRepository tickets, InvoiceRepository invoices, TicketPartRepository ticketParts, PartRepository parts, UserRepository users) {
        this.tickets = tickets; this.invoices = invoices; this.ticketParts = ticketParts; this.parts = parts; this.users = users;
    }

    @Transactional(readOnly = true)
    public OwnerReport report(LocalDate fromDate, LocalDate toDate) {
        LocalDate to = toDate == null ? LocalDate.now(ZoneOffset.UTC) : toDate;
        LocalDate from = fromDate == null ? to.minusDays(29) : fromDate;
        if (from.isAfter(to)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Report start date must be on or before end date.");
        Instant fromInstant = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toExclusive = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        // Received uses ticket created_at; completed uses status_updated_at for tickets currently in COMPLETED.
        long received = tickets.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(fromInstant, toExclusive);
        long completed = tickets.countCompletedByStatusUpdatedAt(fromInstant, toExclusive);
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        Arrays.stream(RepairStage.values()).forEach(stage -> statusCounts.put(stage.name(), 0L));
        for (Object[] row : tickets.countCurrentStagesCreatedInRange(fromInstant, toExclusive)) statusCounts.put(((RepairStage) row[0]).name(), ((Number) row[1]).longValue());

        // Paid revenue and labor/parts use paid_at; total issued and unpaid use issued_at.
        BigDecimal paid = nz(invoices.sumPaidBetween(fromInstant, toExclusive));
        BigDecimal issued = nz(invoices.sumIssuedBetween(fromInstant, toExclusive));
        BigDecimal unpaid = nz(invoices.sumUnpaidIssuedBetween(fromInstant, toExclusive));
        Object[] breakdown = invoices.sumPaidLaborAndParts(fromInstant, toExclusive).get(0);
        List<DailyRevenue> daily = invoices.paidRevenueByDay(fromInstant, toExclusive).stream()
            .map(row -> new DailyRevenue(asLocalDate(row[0]), nz((BigDecimal) row[1]))).toList();

        // Assigned count uses assigned_at; completed count uses status_updated_at; technician invoice revenue uses invoice issued_at.
        List<TechnicianPerformance> techStats = users.findByRoleIgnoreCaseOrderByFullNameAsc("TECHNICIAN").stream().map(tech ->
            new TechnicianPerformance(tech.getFullName(),
                tickets.countByAssignedTechnicianIdAndAssignedAtGreaterThanEqualAndAssignedAtLessThan(tech.getId(), fromInstant, toExclusive),
                tickets.countByAssignedTechnicianIdAndStageAndStatusUpdatedAtGreaterThanEqualAndStatusUpdatedAtLessThan(tech.getId(), RepairStage.COMPLETED, fromInstant, toExclusive),
                nz(invoices.sumIssuedForTechnician(tech.getId(), fromInstant, toExclusive)))).toList();

        List<TopPart> top = ticketParts.topUsedParts(fromInstant, toExclusive).stream()
            .map(row -> new TopPart((String) row[1], ((Number) row[2]).longValue(), nz((BigDecimal) row[3]))).toList();
        return new OwnerReport(from, to, received, completed, statusCounts, paid, issued, unpaid,
            nz((BigDecimal) breakdown[0]), nz((BigDecimal) breakdown[1]), daily, techStats, top, parts.countLowStock());
    }
    private static LocalDate asLocalDate(Object value) {
        if (value instanceof LocalDate date) return date;
        if (value instanceof java.sql.Date date) return date.toLocalDate();
        throw new IllegalArgumentException("Unsupported daily revenue date type: " + value.getClass().getName());
    }
    private static BigDecimal nz(BigDecimal value) { return value == null ? BigDecimal.ZERO.setScale(2) : value.setScale(2, java.math.RoundingMode.HALF_UP); }
}
