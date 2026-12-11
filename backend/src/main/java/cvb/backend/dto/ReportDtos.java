package cvb.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class ReportDtos {
    private ReportDtos() {}
    public record DailyRevenue(LocalDate date, BigDecimal total) {}
    public record TechnicianPerformance(String name, long assigned, long completed, BigDecimal revenue) {}
    public record TopPart(String name, long quantity, BigDecimal total) {}
    public record OwnerReport(LocalDate from, LocalDate to, long ticketsReceived, long ticketsCompleted,
        Map<String, Long> currentStatusCounts, BigDecimal paidRevenue, BigDecimal totalIssued,
        BigDecimal totalUnpaid, BigDecimal laborRevenue, BigDecimal partsRevenue,
        List<DailyRevenue> revenueByDay, List<TechnicianPerformance> technicians,
        List<TopPart> topParts, long lowStockCount) {}
}
