package com.epam.module4.secretprovider.repository;

import com.epam.module4.secretprovider.entity.Secret;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SecretRepository extends JpaRepository<Secret, Long> {

    boolean existsByTokenHashAndCreatedAtAfter(String tokenHash, Instant createdAfter);

    /**
     * Locks the row until the transaction ends, so that two requests cannot both open the secret.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Secret> findWithLockByTokenHash(String tokenHash);

    /**
     * @return how many secrets were deleted
     */
    @Modifying
    @Query("delete from Secret secret where secret.createdAt <= :cutoff")
    int deleteCreatedAtOrBefore(@Param("cutoff") Instant cutoff);
}
