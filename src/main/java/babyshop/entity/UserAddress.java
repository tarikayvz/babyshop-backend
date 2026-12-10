package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_addresses")
@Getter
@Setter
@NoArgsConstructor
public class UserAddress {

    // ==========================================
    // ID
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // USER RELATIONSHIP
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // ==========================================
    // ADDRESS INFORMATION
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
    // DEFAULT ADDRESS FLAGS
    // ==========================================

    @Column(name = "default_shipping", nullable = false)
    private boolean defaultShipping = false;

    @Column(name = "default_billing", nullable = false)
    private boolean defaultBilling = false;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ==========================================
    // ENTITY LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        this.createdAt = now;

        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt = Instant.now();
    }
}