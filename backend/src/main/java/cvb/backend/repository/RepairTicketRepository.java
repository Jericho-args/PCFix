package cvb.backend.repository;

import cvb.backend.model.RepairTicket;
import cvb.backend.model.RepairStage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepairTicketRepository extends JpaRepository<RepairTicket, Long> {
    Optional<RepairTicket> findByTicketCodeAndCustomerId(String ticketCode, Long customerId);
    List<RepairTicket> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<RepairTicket> findAllByOrderByCreatedAtDesc();
    List<RepairTicket> findByAssignedTechnicianIsNullOrderByCreatedAtDesc();
    Optional<RepairTicket> findByTicketCode(String ticketCode);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RepairTicket t where t.ticketCode = :ticketCode")
    Optional<RepairTicket> findByTicketCodeForUpdate(@Param("ticketCode") String ticketCode);
    List<RepairTicket> findByAssignedTechnicianIdOrderByCreatedAtDesc(Long technicianId);
    Optional<RepairTicket> findByTicketCodeAndAssignedTechnicianId(String ticketCode, Long technicianId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RepairTicket t where t.ticketCode = :ticketCode and t.assignedTechnician.id = :technicianId")
    Optional<RepairTicket> findByTicketCodeAndAssignedTechnicianIdForUpdate(@Param("ticketCode") String ticketCode, @Param("technicianId") Long technicianId);
    long countByAssignedTechnicianId(Long technicianId);
    List<RepairTicket> findByStageInOrderByCreatedAtDesc(List<RepairStage> stages);
    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(java.time.Instant from, java.time.Instant to);
    long countByAssignedTechnicianIdAndAssignedAtGreaterThanEqualAndAssignedAtLessThan(Long techId, java.time.Instant from, java.time.Instant to);
    long countByAssignedTechnicianIdAndStageAndStatusUpdatedAtGreaterThanEqualAndStatusUpdatedAtLessThan(Long techId, RepairStage stage, java.time.Instant from, java.time.Instant to);
    @Query("select t.stage, count(t) from RepairTicket t where t.createdAt >= :from and t.createdAt < :to group by t.stage")
    List<Object[]> countCurrentStagesCreatedInRange(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
    @Query("select count(t) from RepairTicket t where t.stage = cvb.backend.model.RepairStage.COMPLETED and t.statusUpdatedAt >= :from and t.statusUpdatedAt < :to")
    long countCompletedByStatusUpdatedAt(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
}
