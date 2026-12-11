package cvb.backend.repository;

import cvb.backend.model.Invoice;
import cvb.backend.model.InvoiceStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    boolean existsByTicketId(Long ticketId);
    List<Invoice> findAllByOrderByIssuedAtDesc();
    List<Invoice> findByStatusOrderByIssuedAtDesc(InvoiceStatus status);
    List<Invoice> findByTicketCustomerIdOrderByIssuedAtDesc(Long customerId);
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.invoiceNumber = :invoiceNumber")
    Optional<Invoice> findByInvoiceNumberForUpdate(@Param("invoiceNumber") String invoiceNumber);
    Optional<Invoice> findByInvoiceNumberAndTicketCustomerId(String invoiceNumber, Long customerId);
    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.status = cvb.backend.model.InvoiceStatus.PAID and i.paidAt >= :from and i.paidAt < :to")
    java.math.BigDecimal sumPaidBetween(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.issuedAt >= :from and i.issuedAt < :to")
    java.math.BigDecimal sumIssuedBetween(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.status = cvb.backend.model.InvoiceStatus.UNPAID and i.issuedAt >= :from and i.issuedAt < :to")
    java.math.BigDecimal sumUnpaidIssuedBetween(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
    @Query("select coalesce(sum(i.laborFee), 0), coalesce(sum(i.partsTotal), 0) from Invoice i where i.status = cvb.backend.model.InvoiceStatus.PAID and i.paidAt >= :from and i.paidAt < :to")
    List<Object[]> sumPaidLaborAndParts(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
    @Query("select cast(i.paidAt as LocalDate), sum(i.total) from Invoice i where i.status = cvb.backend.model.InvoiceStatus.PAID and i.paidAt >= :from and i.paidAt < :to group by cast(i.paidAt as LocalDate) order by cast(i.paidAt as LocalDate)")
    List<Object[]> paidRevenueByDay(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.ticket.assignedTechnician.id = :techId and i.issuedAt >= :from and i.issuedAt < :to")
    java.math.BigDecimal sumIssuedForTechnician(@Param("techId") Long techId, @Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
}
