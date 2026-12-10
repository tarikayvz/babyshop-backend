package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "gift_box_images")
@Getter
@Setter
@NoArgsConstructor
public class GiftBoxImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "gift_box_id",
        nullable = false
    )
    private GiftBox giftBox;

    @Column(
        name = "file_name",
        nullable = false,
        unique = true,
        length = 255
    )
    private String fileName;

    @Column(
        name = "image_url",
        nullable = false,
        length = 1000
    )
    private String imageUrl;

    @Column(name = "alt_text", length = 255)
    private String altText;

    @Column(
        name = "content_type",
        nullable = false,
        length = 100
    )
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "primary_image", nullable = false)
    private boolean primaryImage = false;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @PrePersist
    public void prePersist() {

        createdAt = Instant.now();
    }
}