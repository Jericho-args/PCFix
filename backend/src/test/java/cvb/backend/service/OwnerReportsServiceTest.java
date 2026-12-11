package cvb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cvb.backend.model.RepairStage;
import cvb.backend.repository.InvoiceRepository;
import cvb.backend.repository.PartRepository;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.TicketPartRepository;
import cvb.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class OwnerReportsServiceTest {
    @Mock RepairTicketRepository tickets;
    @Mock InvoiceRepository invoices;
    @Mock TicketPartRepository ticketParts;
    @Mock PartRepository parts;
    @Mock UserRepository users;
    private OwnerReportsService service;

    @BeforeEach void setup() { service = new OwnerReportsService(tickets, invoices, ticketParts, parts, users); }

    @Test void reportUsesInclusiveUtcDateRangeAndCombinesRevenueAndStockMetrics() {
        LocalDate from = LocalDate.of(2026, 12, 1), to = LocalDate.of(2026, 12, 3);
        Instant start = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        when(tickets.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end)).thenReturn(4L);
        when(tickets.countCompletedByStatusUpdatedAt(start, end)).thenReturn(2L);
        when(tickets.countCurrentStagesCreatedInRange(start, end)).thenReturn(Collections.singletonList(new Object[] { RepairStage.RECEIVED, 3L }));
        when(invoices.sumPaidBetween(start, end)).thenReturn(new BigDecimal("120.00"));
        when(invoices.sumIssuedBetween(start, end)).thenReturn(new BigDecimal("150.00"));
        when(invoices.sumUnpaidIssuedBetween(start, end)).thenReturn(new BigDecimal("30.00"));
        when(invoices.sumPaidLaborAndParts(start, end)).thenReturn(Collections.singletonList(new Object[] { new BigDecimal("100.00"), new BigDecimal("20.00") }));
        when(invoices.paidRevenueByDay(start, end)).thenReturn(Collections.singletonList(new Object[] { java.sql.Date.valueOf(to), new BigDecimal("120.00") }));
        when(users.findByRoleIgnoreCaseOrderByFullNameAsc("TECHNICIAN")).thenReturn(List.of());
        when(ticketParts.topUsedParts(start, end)).thenReturn(List.of());
        when(parts.countLowStock()).thenReturn(1L);

        var report = service.report(from, to);

        assertThat(report.from()).isEqualTo(from);
        assertThat(report.to()).isEqualTo(to);
        assertThat(report.ticketsReceived()).isEqualTo(4);
        assertThat(report.ticketsCompleted()).isEqualTo(2);
        assertThat(report.currentStatusCounts()).containsEntry("RECEIVED", 3L).containsEntry("COMPLETED", 0L);
        assertThat(report.paidRevenue()).isEqualByComparingTo("120.00");
        assertThat(report.laborRevenue()).isEqualByComparingTo("100.00");
        assertThat(report.partsRevenue()).isEqualByComparingTo("20.00");
        assertThat(report.revenueByDay()).hasSize(1);
        assertThat(report.lowStockCount()).isEqualTo(1);
    }

    @Test void rejectsInvertedRange() {
        assertThatThrownBy(() -> service.report(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(tickets, invoices, ticketParts, parts, users);
    }

    @Test void emptyDateRangeReturnsZeroTotals() {
        LocalDate from = LocalDate.of(2026, 1, 1), to = LocalDate.of(2026, 1, 2);
        Instant start = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        when(tickets.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end)).thenReturn(0L);
        when(tickets.countCompletedByStatusUpdatedAt(start, end)).thenReturn(0L);
        when(tickets.countCurrentStagesCreatedInRange(start, end)).thenReturn(List.of());
        when(invoices.sumPaidBetween(start, end)).thenReturn(BigDecimal.ZERO);
        when(invoices.sumIssuedBetween(start, end)).thenReturn(BigDecimal.ZERO);
        when(invoices.sumUnpaidIssuedBetween(start, end)).thenReturn(BigDecimal.ZERO);
        when(invoices.sumPaidLaborAndParts(start, end)).thenReturn(Collections.singletonList(new Object[] { BigDecimal.ZERO, BigDecimal.ZERO }));
        when(invoices.paidRevenueByDay(start, end)).thenReturn(List.of());
        when(users.findByRoleIgnoreCaseOrderByFullNameAsc("TECHNICIAN")).thenReturn(List.of());
        when(ticketParts.topUsedParts(start, end)).thenReturn(List.of());
        when(parts.countLowStock()).thenReturn(0L);

        var report = service.report(from, to);

        assertThat(report.ticketsReceived()).isZero();
        assertThat(report.ticketsCompleted()).isZero();
        assertThat(report.paidRevenue()).isEqualByComparingTo("0.00");
        assertThat(report.totalIssued()).isEqualByComparingTo("0.00");
        assertThat(report.totalUnpaid()).isEqualByComparingTo("0.00");
        assertThat(report.laborRevenue()).isEqualByComparingTo("0.00");
        assertThat(report.partsRevenue()).isEqualByComparingTo("0.00");
        assertThat(report.revenueByDay()).isEmpty();
    }
}
