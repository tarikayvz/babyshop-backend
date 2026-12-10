package babyshop.entity;

import java.time.Instant;

import babyshop.enums.ReviewStatus;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
    name = "product_reviews",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_product_review_user_product",
            columnNames = {"user_id", "product_id"}
        )
    }
)
public class ProductReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int rating;

    @Column(length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReviewStatus status = ReviewStatus.PENDING;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderated_by")
    private User moderatedBy;

    @Column(name = "moderated_at")
    private Instant moderatedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ==========================================
    // LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        createdAt = now;
        updatedAt = now;

        if (status == null) {
            status = ReviewStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    // ==========================================
    // DOMAIN METHODS
    // ==========================================

    public boolean isPublished() {
        return status == ReviewStatus.APPROVED;
    }

    public boolean isPending() {
        return status == ReviewStatus.PENDING;
    }

    public boolean isDeleted() {
        return status == ReviewStatus.DELETED;
    }

    public boolean isEditable() {
        return status == ReviewStatus.PENDING
            || status == ReviewStatus.APPROVED
            || status == ReviewStatus.REJECTED;
    }

    public boolean isModeratable() {
        return status == ReviewStatus.PENDING;
    }

    public boolean isVotable() {
        return isPublished();
    }
}