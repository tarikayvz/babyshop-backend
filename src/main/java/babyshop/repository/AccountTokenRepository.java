package babyshop.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import babyshop.entity.AccountToken;
import babyshop.enums.AccountTokenType;

public interface AccountTokenRepository
        extends JpaRepository<AccountToken, Long> {

    Optional<AccountToken> findByTokenHash(
        String tokenHash
    );

    Optional<AccountToken>
        findFirstByUserIdAndTokenTypeOrderByCreatedAtDescIdDesc(

            Long userId,

            AccountTokenType tokenType
        );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT t
        FROM AccountToken t
        WHERE t.tokenHash = :tokenHash
        """)
    Optional<AccountToken> findByTokenHashForUpdate(

        @Param("tokenHash") String tokenHash
    );

    @Modifying
    @Query("""
        UPDATE AccountToken t
        SET t.revokedAt = :now
        WHERE t.user.id = :userId
          AND t.tokenType = :tokenType
          AND t.usedAt IS NULL
          AND t.revokedAt IS NULL
        """)
    int revokeUnusedTokens(

        @Param("userId") Long userId,

        @Param("tokenType") AccountTokenType tokenType,

        @Param("now") Instant now
    );

    @Modifying
    @Query("""
        DELETE FROM AccountToken t
        WHERE t.expiresAt < :cutoff
        """)
    int deleteExpiredTokens(

        @Param("cutoff") Instant cutoff
    );
}