package com.epam.module4.secretprovider.repository;

import com.epam.module4.secretprovider.entity.Secret;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SecretRepository extends JpaRepository<Secret, Long> {

    boolean existsByTokenHash(String tokenHash);

    /**
     * Locks the row until the transaction ends, so that two requests cannot both open the secret.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Secret> findWithLockByTokenHash(String tokenHash);
}
