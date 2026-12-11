package cvb.backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ticket_parts")
@Getter @Setter @NoArgsConstructor
public class TicketPart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "ticket_id", nullable = false) private RepairTicket ticket;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "part_id", nullable = false) private Part part;
    @Column(name = "quantity_used", nullable = false) private Integer quantityUsed;
    @Column(name = "unit_price_at_use", nullable = false, precision = 12, scale = 2) private BigDecimal unitPriceAtUse;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "added_by", nullable = false) private User addedBy;
    @Column(name = "added_at", nullable = false, updatable = false) private Instant addedAt;
    @PrePersist void onCreate() { if (addedAt == null) addedAt = Instant.now(); }
}
