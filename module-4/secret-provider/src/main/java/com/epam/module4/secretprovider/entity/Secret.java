package com.epam.module4.secretprovider.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;

/**
 * A secret that waits to be opened once. It is stored encrypted, under a key that only the token in
 * its link gives, and the token itself is stored only as a hash. So the database holds neither the
 * links nor anything they would reveal.
 */
@Entity
@Table(name = "secrets")
public class Secret {

    public static final int MAX_CONTENT_LENGTH = 10_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "encrypted_content", nullable = false)
    private byte[] encryptedContent;

    @Column(name = "created_by", nullable = false, length = 254)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Required by JPA. */
    protected Secret() {
    }

    public Secret(String tokenHash, byte[] encryptedContent, String createdBy, Instant createdAt) {
        this.tokenHash = tokenHash;
        this.encryptedContent = encryptedContent.clone();
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public boolean isExpiredAt(Instant now, Duration ttl) {
        return !now.isBefore(createdAt.plus(ttl));
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public byte[] getEncryptedContent() {
        return encryptedContent.clone();
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
