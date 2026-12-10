package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.ShipmentStatus;
import babyshop.enums.ShipmentHistorySource;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "shipment_histories")
@Getter
@Setter
@NoArgsConstructor
public class ShipmentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private ShipmentStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "new_status",
        nullable = false,
        length = 30
    )
    private ShipmentStatus newStatus;

    @Column(length = 500)
    private String description;

    @Column(length = 255)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ShipmentHistorySource source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by")
    private User changedBy;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {

        createdAt = Instant.now();
    }
}