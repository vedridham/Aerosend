package com.ridham.aerosend.service;

import com.ridham.aerosend.domain.Transfer;
import com.ridham.aerosend.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;

@Service
public class CleanupService {

    private final TransferRepository transferRepository;

    @Value("${aerosend.storage.upload-dir}")
    private String uploadDir;

    public CleanupService(TransferRepository transferRepository) {
        this.transferRepository = transferRepository;
    }

    // Runs every 10 minutes
    @Scheduled(fixedRate = 600000)
    public void cleanupExpiredFiles() throws Exception {

        List<Transfer> expired = transferRepository.findAll()
                .stream()
                .filter(t -> t.getExpiresAt().isBefore(Instant.now()) || !t.isActive())
                .toList();

        for (Transfer t : expired) {
            Path path = Paths.get(uploadDir).resolve(t.getStoredFileName());
            Files.deleteIfExists(path);
            transferRepository.delete(t);
        }
    }
}