package cvb.backend.repository;

import cvb.backend.model.RepairTicket;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairTicketRepository extends JpaRepository<RepairTicket, Long> {
    Optional<RepairTicket> findByTicketCode(String ticketCode);
    List<RepairTicket> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
