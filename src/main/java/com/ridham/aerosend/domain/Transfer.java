package com.ridham.aerosend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "transfers",
        indexes = {
                @Index(name = "idx_transfers_code", columnList = "code", unique = true),
                @Index(name = "idx_transfers_expires_at", columnList = "expiresAt")
        }
)
public class Transfer {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false, unique = true, length = 6)
    private String code;

    @Column(nullable = false)
    private String originalFileName;

    @Column(nullable = false)
    private String storedFileName;

    @Column(nullable = false)
    private long sizeBytes;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int downloadCount;

    @Column(nullable = false)
    private boolean active;

    @Column
    private String downloadPassword;

    @Column(nullable = false)
    private int maxDownloads;

    protected Transfer() {
        // JPA
    }

    public Transfer(UUID id,
                    String code,
                    String originalFileName,
                    String storedFileName,
                    long sizeBytes,
                    Instant createdAt,
                    Instant expiresAt,
                    int maxDownloads) {

        this.id = id;
        this.code = code;
        this.originalFileName = originalFileName;
        this.storedFileName = storedFileName;
        this.sizeBytes = sizeBytes;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.downloadCount = 0;
        this.active = true;
        this.downloadPassword = null;
        this.maxDownloads = maxDownloads;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public String getStoredFileName() {
        return storedFileName;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public int getDownloadCount() {
        return downloadCount;
    }

    public boolean isActive() {
        return active;
    }

    public String getDownloadPassword() {
        return downloadPassword;
    }

    public void setDownloadPassword(String downloadPassword) {
        this.downloadPassword = downloadPassword;
    }

    public int getMaxDownloads() {
        return maxDownloads;
    }

    public void incrementDownloadCount() {
        this.downloadCount++;
    }

    public void deactivate() {
        this.active = false;
    }
}