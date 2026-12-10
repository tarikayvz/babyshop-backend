package babyshop.service;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShippingConfigurationLockService {

    private static final long LOCK_KEY = 2026120101L;

    private final EntityManager entityManager;

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockConfiguration() {

        entityManager.createNativeQuery("""
            SELECT 1
            FROM pg_advisory_xact_lock(:lockKey)
            """)
            .setParameter("lockKey", LOCK_KEY)
            .getSingleResult();
    }
}