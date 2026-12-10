package babyshop.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import babyshop.entity.CustomGiftBoxSettings;

public interface CustomGiftBoxSettingsRepository

        extends JpaRepository<CustomGiftBoxSettings, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM CustomGiftBoxSettings s
        WHERE s.id = :id
    """)
    Optional<CustomGiftBoxSettings> findByIdForUpdate(

            @Param("id") Long id
    );
}