package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import babyshop.dto.returns.ExchangeResponse;
import babyshop.dto.returns.ExchangeItemResponse;

import babyshop.enums.ExchangeStatus;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class ReturnExchangeRepository {

    private final JdbcTemplate jdbcTemplate;

    // ==========================================
    // CREATE EXCHANGE
    // ==========================================

    public Long createExchange(

            Long returnId,

            String exchangeNumber,

            String carrierName,

            String trackingNumber) {

        return jdbcTemplate.queryForObject(

                """
                INSERT INTO return_exchanges (
                    return_request_id,
                    exchange_number,
                    carrier_name,
                    tracking_number,
                    status
                )
                VALUES (?, ?, ?, ?, 'SHIPPED')
                RETURNING id
                """,

                Long.class,

                returnId,

                exchangeNumber,

                carrierName,

                trackingNumber
        );
    }

    // ==========================================
    // CREATE EXCHANGE ITEM
    // ==========================================

    public void createItem(

            Long exchangeId,

            Long returnItemId,

            Long productId,

            Long variantId,

            String productName,

            String sku,

            int quantity) {

        jdbcTemplate.update(

                """
                INSERT INTO return_exchange_items (
                    exchange_id,
                    return_item_id,
                    product_id,
                    variant_id,
                    product_name,
                    sku,
                    quantity
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,

                exchangeId,

                returnItemId,

                productId,

                variantId,

                productName,

                sku,

                quantity
        );
    }

    // ==========================================
    // FIND EXCHANGE
    // ==========================================

    public Optional<ExchangeResponse> findByReturnId(
            Long returnId) {

        List<ExchangeResponse> results =
                jdbcTemplate.query(

                        """
                        SELECT *
                        FROM return_exchanges
                        WHERE return_request_id = ?
                        """,

                        (rs, rowNum) -> new ExchangeResponse(

                                rs.getLong("id"),

                                rs.getLong("return_request_id"),

                                rs.getString("exchange_number"),

                                ExchangeStatus.valueOf(
                                        rs.getString("status")
                                ),

                                rs.getString("carrier_name"),

                                rs.getString("tracking_number"),

                                List.of(),

                                rs.getTimestamp("shipped_at")
                                        .toInstant(),

                                rs.getTimestamp("delivered_at")
                                        == null

                                        ? null

                                        : rs.getTimestamp(
                                                "delivered_at"
                                        ).toInstant(),

                                rs.getTimestamp("created_at")
                                        .toInstant()
                        ),

                        returnId
                );

        return results.stream()

                .findFirst()

                .map(exchange -> new ExchangeResponse(

                        exchange.id(),

                        exchange.returnId(),

                        exchange.exchangeNumber(),

                        exchange.status(),

                        exchange.carrierName(),

                        exchange.trackingNumber(),

                        findItems(exchange.id()),

                        exchange.shippedAt(),

                        exchange.deliveredAt(),

                        exchange.createdAt()
                ));
    }

    // ==========================================
    // FIND EXCHANGE ITEMS
    // ==========================================

    public List<ExchangeItemResponse> findItems(
            Long exchangeId) {

        return jdbcTemplate.query(

                """
                SELECT *
                FROM return_exchange_items
                WHERE exchange_id = ?
                ORDER BY id ASC
                """,

                (rs, rowNum) -> new ExchangeItemResponse(

                        rs.getLong("id"),

                        rs.getLong("return_item_id"),

                        rs.getLong("product_id"),

                        rs.getObject(
                                "variant_id",
                                Long.class
                        ),

                        rs.getString("product_name"),

                        rs.getString("sku"),

                        rs.getInt("quantity")
                ),

                exchangeId
        );
    }

    // ==========================================
    // COMPLETE DELIVERY
    // ==========================================

    public int markDelivered(Long exchangeId) {

        return jdbcTemplate.update(

                """
                UPDATE return_exchanges
                SET status = 'DELIVERED',
                    delivered_at = NOW(),
                    updated_at = NOW()
                WHERE id = ?
                  AND status = 'SHIPPED'
                """,

                exchangeId
        );
    }
}