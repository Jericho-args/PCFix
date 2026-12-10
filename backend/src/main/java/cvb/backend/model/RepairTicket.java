package cvb.backend.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "repair_tickets")
@Getter
@Setter
@NoArgsConstructor
public class RepairTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_code", nullable = false, unique = true, length = 30)
    private String ticketCode;

    @Column(name = "device_type", length = 60)
    private String deviceType;

    @Column(name = "brand_model", length = 140)
    private String brandModel;

    @Column(name = "device_name", nullable = false, length = 160)
    private String deviceName;

    @Column(name = "issue_description", length = 500)
    private String issueDescription;

    @Column(name = "contact_number", length = 40)
    private String contactNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RepairStage stage = RepairStage.RECEIVED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_technician_id")
    private User assignedTechnician;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "labor_fee", precision = 10, scale = 2)
    private BigDecimal laborFee;

    @Column(name = "status_updated_at")
    private Instant statusUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.stage == null) {
            this.stage = RepairStage.RECEIVED;
        }
    }
}
