package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.OrderAddressType;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "order_addresses")
@Getter
@Setter
@NoArgsConstructor
public class OrderAddress {

    // ==========================================
    // ID
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // ORDER RELATIONSHIP
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // ==========================================
    // ADDRESS TYPE
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(name = "address_type",
            nullable = false,
            length = 20)
    private OrderAddressType addressType;

    // ==========================================
    // ADDRESS SNAPSHOT
    // ==========================================

    @Column(nullable = false, length = 50)
    private String title;

    @Column(name = "first_name",
            nullable = false,
            length = 50)
    private String firstName;

    @Column(name = "last_name",
            nullable = false,
            length = 50)
    private String lastName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(name = "country_code",
            nullable = false,
            length = 2)
    private String countryCode = "TR";

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String district;

    @Column(length = 150)
    private String neighborhood;

    @Column(name = "address_line",
            nullable = false,
            length = 500)
    private String addressLine;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    // ==========================================
    // TIMESTAMP
    // ==========================================

    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {

        this.createdAt = Instant.now();
    }
}