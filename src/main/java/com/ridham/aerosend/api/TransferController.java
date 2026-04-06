package com.ridham.aerosend.api;

import com.ridham.aerosend.domain.Transfer;
import com.ridham.aerosend.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class TransferController {

    @Value("${aerosend.storage.upload-dir}")
    private String uploadDir;

    private final TransferRepository transferRepository;

    public TransferController(TransferRepository transferRepository) {
        this.transferRepository = transferRepository;
    }

    @PostMapping("/transfers")
    public String createTransfer(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "password", required = false) String password,
            @RequestParam(value = "maxDownloads", required = false) Integer maxDownloads
    ) throws Exception {

        if (file.isEmpty()) {
            return "Error: file is empty";
        }

        if (maxDownloads == null || maxDownloads <= 0) {
            maxDownloads = 1;
        }

        String originalFileName = file.getOriginalFilename();
        String storedFileName = java.util.UUID.randomUUID() + "-" + originalFileName;

        java.nio.file.Path dir = java.nio.file.Paths.get(uploadDir);
        java.nio.file.Files.createDirectories(dir);

        java.nio.file.Path destination = dir.resolve(storedFileName);
        file.transferTo(destination.toFile());

        String code = null;

        for (int attempt = 1; attempt <= 5; attempt++) {
            String candidate = String.format("%06d",
                    new java.util.Random().nextInt(1_000_000));

            if (!transferRepository.existsByCode(candidate)) {
                code = candidate;
                break;
            }
        }

        if (code == null) {
            return "Error: could not generate unique code";
        }

        java.util.UUID id = java.util.UUID.randomUUID();
        long sizeBytes = file.getSize();
        java.time.Instant now = java.time.Instant.now();
        java.time.Instant expires = now.plusSeconds(24 * 60 * 60);

        Transfer t = new Transfer(
                id,
                code,
                originalFileName,
                storedFileName,
                sizeBytes,
                now,
                expires,
                maxDownloads
        );

        if (password != null && !password.isBlank()) {
            t.setDownloadPassword(password);
        }

        transferRepository.save(t);

        return "Saved as: " + storedFileName + " | Code: " + code;
    }

    @GetMapping("/download/{code}")
    public ResponseEntity<?> downloadFile(
            @PathVariable String code,
            @RequestParam(value = "password", required = false) String password
    ) throws Exception {

        Transfer t = transferRepository.findByCode(code).orElse(null);

        if (t == null) {
            return ResponseEntity.badRequest().body("❌ Invalid Code");
        }

        if (!t.isActive()) {
            return ResponseEntity.badRequest().body("❌ Code Expired");
        }

        if (t.getExpiresAt().isBefore(java.time.Instant.now())) {
            return ResponseEntity.badRequest().body("❌ Code Expired");
        }

        if (t.getDownloadCount() >= t.getMaxDownloads()) {
            t.deactivate();
            transferRepository.save(t);
            return ResponseEntity.badRequest().body("❌ Download limit reached");
        }

        if (t.getDownloadPassword() != null) {
            if (password == null || !password.equals(t.getDownloadPassword())) {
                return ResponseEntity.badRequest().body("🔒 Password Required");
            }
        }

        java.nio.file.Path filePath = java.nio.file.Paths
                .get(uploadDir)
                .resolve(t.getStoredFileName());

        Resource resource = new UrlResource(filePath.toUri());

        if (!resource.exists() || !resource.isReadable()) {
            return ResponseEntity.badRequest().body("❌ File Missing");
        }

        t.incrementDownloadCount();

        if (t.getDownloadCount() >= t.getMaxDownloads()) {
            t.deactivate();
        }

        transferRepository.save(t);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + t.getOriginalFileName() + "\""
                )
                .body(resource);
    }

    @GetMapping("/info/{code}")
    public String fileInfo(@PathVariable String code) {

        Transfer t = transferRepository.findByCode(code).orElse(null);

        if (t == null) {
            return """
                <html>
                <body style="font-family:Arial,sans-serif;padding:30px;background:#f8fafc;">
                    <div style="max-width:600px;margin:auto;background:white;padding:24px;border-radius:16px;box-shadow:0 10px 30px rgba(0,0,0,0.08);">
                        <h2 style="color:#dc2626;">❌ Invalid Code</h2>
                        <p>The code you entered does not exist.</p>
                    </div>
                </body>
                </html>
                """;
        }

        if (!t.isActive()) {
            return """
                <html>
                <body style="font-family:Arial,sans-serif;padding:30px;background:#f8fafc;">
                    <div style="max-width:600px;margin:auto;background:white;padding:24px;border-radius:16px;box-shadow:0 10px 30px rgba(0,0,0,0.08);">
                        <h2 style="color:#dc2626;">❌ Code Expired</h2>
                        <p>This transfer is no longer active.</p>
                    </div>
                </body>
                </html>
                """;
        }

        if (t.getExpiresAt().isBefore(java.time.Instant.now())) {
            return """
                <html>
                <body style="font-family:Arial,sans-serif;padding:30px;background:#f8fafc;">
                    <div style="max-width:600px;margin:auto;background:white;padding:24px;border-radius:16px;box-shadow:0 10px 30px rgba(0,0,0,0.08);">
                        <h2 style="color:#dc2626;">❌ Code Expired</h2>
                        <p>This transfer has expired.</p>
                    </div>
                </body>
                </html>
                """;
        }

        long kb = t.getSizeBytes() / 1024;

        String protection = (t.getDownloadPassword() == null)
                ? "No Password"
                : "Password Protected";

        return """
            <html>
            <body style="font-family:Arial,sans-serif;padding:30px;background:#f8fafc;">
                <div style="max-width:700px;margin:auto;background:white;padding:28px;border-radius:18px;box-shadow:0 10px 30px rgba(0,0,0,0.08);">
                    <h1 style="margin-bottom:20px;color:#0f172a;">📄 File Info</h1>

                    <p style="font-size:18px;margin:10px 0;"><b>File:</b> %s</p>
                    <p style="font-size:18px;margin:10px 0;"><b>Size:</b> %d KB</p>
                    <p style="font-size:18px;margin:10px 0;"><b>Downloads:</b> %d</p>
                    <p style="font-size:18px;margin:10px 0;"><b>Max Downloads:</b> %d</p>
                    <p style="font-size:18px;margin:10px 0;"><b>Expires At:</b> %s</p>
                    <p style="font-size:18px;margin:10px 0;"><b>Security:</b> %s</p>
                    <p style="font-size:18px;margin:10px 0;color:#16a34a;"><b>Status:</b> Active</p>
                </div>
            </body>
            </html>
            """.formatted(
                t.getOriginalFileName(),
                kb,
                t.getDownloadCount(),
                t.getMaxDownloads(),
                t.getExpiresAt(),
                protection
        );
    }

}