package cvb.backend.repository;

import cvb.backend.model.TicketPart;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface TicketPartRepository extends JpaRepository<TicketPart, Long> {
    List<TicketPart> findByTicketTicketCodeOrderByAddedAtAsc(String ticketCode);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select tp from TicketPart tp where tp.id = :id and tp.ticket.ticketCode = :ticketCode")
    Optional<TicketPart> findByIdAndTicketTicketCodeForUpdate(@Param("id") Long id, @Param("ticketCode") String ticketCode);
    List<TicketPart> findByAddedAtBetween(java.time.Instant from, java.time.Instant to);
    @org.springframework.data.jpa.repository.Query("select tp.part.id, tp.part.name, sum(tp.quantityUsed), sum(tp.unitPriceAtUse * tp.quantityUsed) from TicketPart tp where tp.addedAt >= :from and tp.addedAt < :to group by tp.part.id, tp.part.name order by sum(tp.quantityUsed) desc")
    List<Object[]> topUsedParts(@org.springframework.data.repository.query.Param("from") java.time.Instant from, @org.springframework.data.repository.query.Param("to") java.time.Instant to);
}
