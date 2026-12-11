package cvb.backend.model;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stock_movements")
@Getter @Setter @NoArgsConstructor
public class StockMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "part_id", nullable = false) private Part part;
    @Column(name = "quantity_change", nullable = false) private Integer quantityChange;
    @Column(nullable = false, length = 40) private String reason;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "changed_by", nullable = false) private User changedBy;
    @Column(name = "changed_at", nullable = false, updatable = false) private Instant changedAt;
    @PrePersist void onCreate() { if (changedAt == null) changedAt = Instant.now(); }
}
