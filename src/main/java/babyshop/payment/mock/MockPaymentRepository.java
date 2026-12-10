package babyshop.payment.mock;

import java.math.BigDecimal;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import org.springframework.stereotype.Repository;

import org.springframework.context.annotation.Profile;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import babyshop.enums.ProviderPaymentStatus;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
@Profile("dev & !prod & !production")
@ConditionalOnProperty(
        prefix = "app.payment.mock",
        name = "enabled",
        havingValue = "true"
)
public class MockPaymentRepository {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final JdbcTemplate jdbcTemplate;

    // ==========================================
    // SESSION ROW MAPPER
    // ==========================================

    private static final RowMapper<MockPaymentSession>
            SESSION_MAPPER = (rs, rowNum) ->

            new MockPaymentSession(

                rs.getString("payment_number"),

                rs.getString("provider_payment_id"),

                rs.getString("session_id"),

                rs.getBigDecimal("amount"),

                rs.getString("currency"),

                ProviderPaymentStatus.valueOf(
                    rs.getString("status")
                ),

                rs.getBigDecimal("refunded_amount"),

                readInstant(rs, "expires_at"),

                readInstant(rs, "paid_at")
            );

    // ==========================================
    // REFUND ROW MAPPER
    // ==========================================

    private static final RowMapper<MockPaymentRefund>
            REFUND_MAPPER = (rs, rowNum) ->

            new MockPaymentRefund(

                rs.getString("refund_number"),

                rs.getString("payment_number"),

                rs.getString("provider_refund_id"),

                rs.getBigDecimal("amount"),

                rs.getString("currency"),

                rs.getString("reason"),

                readInstant(rs, "completed_at")
            );

    // ==========================================
    // CREATE SESSION
    // ==========================================

    public boolean createSession(
            MockPaymentSession session
    ) {

        String sql = """
                INSERT INTO mock_payment_sessions (
                    payment_number,
                    provider_payment_id,
                    session_id,
                    amount,
                    currency,
                    status,
                    refunded_amount,
                    expires_at,
                    paid_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (payment_number)
                DO NOTHING
                """;

        int affectedRows = jdbcTemplate.update(

                sql,

                session.paymentNumber(),

                session.providerPaymentId(),

                session.sessionId(),

                session.amount(),

                session.currency(),

                session.status().name(),

                session.refundedAmount(),

                toOffsetDateTime(
                    session.expiresAt()
                ),

                toOffsetDateTime(
                    session.paidAt()
                )
        );

        return affectedRows == 1;
    }

    // ==========================================
    // FIND SESSION
    // ==========================================

    public Optional<MockPaymentSession>
            findByPaymentNumber(
                    String paymentNumber
    ) {

        String sql = """
                SELECT *
                FROM mock_payment_sessions
                WHERE payment_number = ?
                """;

        return jdbcTemplate.query(

                sql,

                SESSION_MAPPER,

                paymentNumber

        ).stream().findFirst();
    }

    // ==========================================
    // FIND SESSION FOR UPDATE
    // ==========================================

    public Optional<MockPaymentSession>
            findByPaymentNumberForUpdate(
                    String paymentNumber
    ) {

        String sql = """
                SELECT *
                FROM mock_payment_sessions
                WHERE payment_number = ?
                FOR UPDATE
                """;

        return jdbcTemplate.query(

                sql,

                SESSION_MAPPER,

                paymentNumber

        ).stream().findFirst();
    }

    // ==========================================
    // FIND BY PROVIDER PAYMENT ID
    // ==========================================

    public Optional<MockPaymentSession>
            findByProviderPaymentId(
                    String providerPaymentId
    ) {

        String sql = """
                SELECT *
                FROM mock_payment_sessions
                WHERE provider_payment_id = ?
                """;

        return jdbcTemplate.query(

                sql,

                SESSION_MAPPER,

                providerPaymentId

        ).stream().findFirst();
    }

    // ==========================================
    // FIND BY SESSION ID
    // ==========================================

    public Optional<MockPaymentSession>
            findBySessionId(
                    String sessionId
    ) {

        String sql = """
                SELECT *
                FROM mock_payment_sessions
                WHERE session_id = ?
                """;

        return jdbcTemplate.query(

                sql,

                SESSION_MAPPER,

                sessionId

        ).stream().findFirst();
    }

    // ==========================================
    // MARK PAYMENT SUCCEEDED
    // ==========================================

    public boolean markSucceeded(
            String paymentNumber,
            Instant paidAt
    ) {

        String sql = """
                UPDATE mock_payment_sessions
                SET status = 'SUCCEEDED',
                    paid_at = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE payment_number = ?
                  AND status = 'PENDING'
                  AND expires_at > CURRENT_TIMESTAMP
                """;

        return jdbcTemplate.update(

                sql,

                toOffsetDateTime(paidAt),

                paymentNumber

        ) == 1;
    }

    // ==========================================
    // MARK PAYMENT FAILED
    // ==========================================

    public boolean markFailed(
            String paymentNumber
    ) {

        String sql = """
                UPDATE mock_payment_sessions
                SET status = 'FAILED',
                    updated_at = CURRENT_TIMESTAMP
                WHERE payment_number = ?
                  AND status = 'PENDING'
                  AND expires_at > CURRENT_TIMESTAMP
                """;

        return jdbcTemplate.update(

                sql,

                paymentNumber

        ) == 1;
    }

    // ==========================================
    // MARK PAYMENT EXPIRED
    // ==========================================

    public boolean markExpired(
            String paymentNumber
    ) {

        String sql = """
                UPDATE mock_payment_sessions
                SET status = 'EXPIRED',
                    updated_at = CURRENT_TIMESTAMP
                WHERE payment_number = ?
                  AND status = 'PENDING'
                  AND expires_at <= CURRENT_TIMESTAMP
                """;

        return jdbcTemplate.update(

                sql,

                paymentNumber

        ) == 1;
    }

    // ==========================================
    // INCREASE REFUNDED AMOUNT
    // ==========================================

    public boolean increaseRefundedAmount(
            String paymentNumber,
            BigDecimal amount
    ) {

        if (amount == null
                || amount.signum() <= 0) {

            throw new IllegalArgumentException(
                "Refund amount must be positive"
            );
        }

        String sql = """
                UPDATE mock_payment_sessions
                SET refunded_amount =
                        refunded_amount + ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE payment_number = ?
                  AND status = 'SUCCEEDED'
                  AND refunded_amount + ? <= amount
                """;

        return jdbcTemplate.update(

                sql,

                amount,

                paymentNumber,

                amount

        ) == 1;
    }

    // ==========================================
    // CREATE REFUND
    // ==========================================

    public void createRefund(
            MockPaymentRefund refund
    ) {

        String sql = """
                INSERT INTO mock_payment_refunds (
                    refund_number,
                    payment_number,
                    provider_refund_id,
                    amount,
                    currency,
                    reason,
                    completed_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(

                sql,

                refund.refundNumber(),

                refund.paymentNumber(),

                refund.providerRefundId(),

                refund.amount(),

                refund.currency(),

                refund.reason(),

                toOffsetDateTime(
                    refund.completedAt()
                )
        );
    }

    // ==========================================
    // FIND REFUND
    // ==========================================

    public Optional<MockPaymentRefund>
            findByRefundNumber(
                    String refundNumber
    ) {

        String sql = """
                SELECT *
                FROM mock_payment_refunds
                WHERE refund_number = ?
                """;

        return jdbcTemplate.query(

                sql,

                REFUND_MAPPER,

                refundNumber

        ).stream().findFirst();
    }

    // ==========================================
    // FIND PAYMENT REFUNDS
    // ==========================================

    public List<MockPaymentRefund>
            findRefundsByPaymentNumber(
                    String paymentNumber
    ) {

        String sql = """
                SELECT *
                FROM mock_payment_refunds
                WHERE payment_number = ?
                ORDER BY created_at ASC,
                         refund_number ASC
                """;

        return jdbcTemplate.query(

                sql,

                REFUND_MAPPER,

                paymentNumber
        );
    }

    // ==========================================
    // SUM REFUNDS
    // ==========================================

    public BigDecimal sumRefundedAmount(
            String paymentNumber
    ) {

        String sql = """
                SELECT COALESCE(SUM(amount), 0)
                FROM mock_payment_refunds
                WHERE payment_number = ?
                """;

        BigDecimal result =
                jdbcTemplate.queryForObject(

                    sql,

                    BigDecimal.class,

                    paymentNumber
                );

        return result == null
                ? BigDecimal.ZERO
                : result;
    }

    // ==========================================
    // DATE HELPERS
    // ==========================================

    private static Instant readInstant(
            ResultSet rs,
            String columnName
    ) throws SQLException {

        OffsetDateTime value = rs.getObject(

                columnName,

                OffsetDateTime.class
        );

        return value == null
                ? null
                : value.toInstant();
    }

    private static OffsetDateTime toOffsetDateTime(
            Instant instant
    ) {

        return instant == null
                ? null
                : instant.atOffset(ZoneOffset.UTC);
    }
}