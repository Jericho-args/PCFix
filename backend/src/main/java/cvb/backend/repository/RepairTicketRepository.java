package cvb.backend.repository;

import cvb.backend.model.RepairTicket;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairTicketRepository extends JpaRepository<RepairTicket, Long> {
    Optional<RepairTicket> findByTicketCodeAndCustomerId(String ticketCode, Long customerId);
    List<RepairTicket> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<RepairTicket> findAllByOrderByCreatedAtDesc();
    List<RepairTicket> findByAssignedTechnicianIsNullOrderByCreatedAtDesc();
    Optional<RepairTicket> findByTicketCode(String ticketCode);
    List<RepairTicket> findByAssignedTechnicianIdOrderByCreatedAtDesc(Long technicianId);
    Optional<RepairTicket> findByTicketCodeAndAssignedTechnicianId(String ticketCode, Long technicianId);
    long countByAssignedTechnicianId(Long technicianId);
}
