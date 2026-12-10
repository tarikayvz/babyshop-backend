package babyshop.service;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import babyshop.entity.Product;
import babyshop.enums.ProductStatus;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class FavoriteNotificationService {
    private final JdbcTemplate jdbcTemplate;
    private final NotificationEventService notificationEventService;

    public BigDecimal effectivePrice(Product product) {
        return product.getSalePrice() == null ? product.getPrice() : product.getSalePrice();
    }

    private boolean eligible(Product product) {
        if (product.getStatus() != ProductStatus.ACTIVE || product.isHasVariants()) return false;
        var category = product.getCategory();
        while (category != null) {
            if (!category.isActive()) return false;
            category = category.getParent();
        }
        return true;
    }

    private java.util.List<Long> customers(Long productId) {
        return jdbcTemplate.queryForList("""
            SELECT f.user_id FROM favorites f JOIN users u ON u.id = f.user_id
            WHERE f.product_id = ? AND u.active = TRUE AND u.role = 'CUSTOMER'
            ORDER BY f.user_id
            """, Long.class, productId);
    }

    public void priceChanged(Product product, BigDecimal previousPrice) {
        if (!eligible(product)) return;
        BigDecimal price = effectivePrice(product);
        if (price.compareTo(previousPrice) >= 0) return;
        String eventId = UUID.randomUUID().toString();
        for (Long userId : customers(product.getId())) {
            notificationEventService.productPriceDropped(userId, product.getId(),
                product.getName(), previousPrice, price, eventId);
        }
    }

    public void backInStock(Product product, Long movementId) {
        if (!eligible(product)) return;
        for (Long userId : customers(product.getId())) {
            notificationEventService.productBackInStock(userId, product.getId(),
                product.getName(), movementId.toString());
        }
    }
}
