package com.safeshare.service;

import com.safeshare.model.FileEntity;
import com.safeshare.repository.FileRepository;
import com.safeshare.util.EncryptionUtil;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

@Service
public class FileService {

    private final FileRepository fileRepository;
    private final EmailService emailService;

    /** Allowed image MIME types for the security check. */
    private static final List<String> ALLOWED_IMAGE_TYPES = Arrays.asList(
            "image/jpeg", "image/png", "image/gif", "image/webp");

    /**
     * Default file expiry: 24 hours. Can be made configurable via
     * application.properties
     */
    private static final int EXPIRY_HOURS = 24;

    public FileService(FileRepository fileRepository, EmailService emailService) {
        this.fileRepository = fileRepository;
        this.emailService = emailService;
    }

    // =========================================================================
    // AUTOMATIC FILE EXPIRY SCHEDULER (DISABLED FOR PERMANENT STORAGE)
    // =========================================================================

    /**
     * DISALBED: Runs every hour and permanently deletes all expired files from the
     * database.
     * Files are automatically expired after {@link #EXPIRY_HOURS} hours of upload.
     *
     * Cron: "0 0 * * * *" = top of every hour.
     */
    /*
     * @Scheduled(cron = "0 0 * * * *")
     * 
     * @Transactional
     * public void cleanupExpiredFiles() {
     * LocalDateTime now = LocalDateTime.now();
     * long count = fileRepository.countByExpiresAtBefore(now);
     * if (count > 0) {
     * System.out.println("[EXPIRY CLEANUP] Deleting " + count +
     * " expired file(s) from database at " + now);
     * fileRepository.deleteByExpiresAtBefore(now);
     * System.out.println("[EXPIRY CLEANUP] Done. " + count +
     * " file(s) permanently deleted.");
     * } else {
     * System.out.println("[EXPIRY CLEANUP] No expired files found at " + now);
     * }
     * }
     */

    // =========================================================================
    // SINGLE FILE UPLOAD (with AES-256-GCM encryption)
    // =========================================================================

    public String uploadFile(MultipartFile file, String phone, String email, String whatsapp) throws Exception {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        byte[] processedData = file.getBytes();
        String contentType = file.getContentType();

        // --- Image Security: MIME validation + EXIF metadata stripping ---
        if (contentType != null && contentType.startsWith("image/")) {
            System.out.println("[SECURITY] Validating image: " + file.getOriginalFilename());
            if (!ALLOWED_IMAGE_TYPES.contains(contentType)) {
                throw new IllegalArgumentException("Unsupported image type: " + contentType);
            }
            processedData = sanitizeImage(processedData, contentType);
            System.out.println("[SECURITY] EXIF/metadata stripped from image.");
        }

        // --- Security scan simulation ---
        simulateSecurityScan(file.getOriginalFilename());

        // --- AES-256-GCM Encryption ---
        System.out.println("[ENCRYPTION] Encrypting file with AES-256-GCM...");
        byte[] encryptedData = EncryptionUtil.encrypt(processedData);
        System.out.println(
                "[ENCRYPTION] File encrypted successfully. Encrypted size: " + encryptedData.length + " bytes");

        String code = generateUniqueCode();
        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown_file";

        FileEntity fileEntity = new FileEntity(code, originalFilename, encryptedData, phone);
        fileEntity.setRecipientEmail(email);
        fileEntity.setWhatsappNumber(whatsapp);
        // expiresAt is already set to now + 24h inside the FileEntity constructor
        fileRepository.save(fileEntity);

        System.out.println("[FILE STORED] Code: " + code + " | Expires: " + fileEntity.getExpiresAt());

        // --- Notify recipients ---
        if (email != null && !email.trim().isEmpty()) {
            emailService.sendAccessCodeWithAttachment(email.trim(), code, originalFilename, file);
        }
        if (whatsapp != null && !whatsapp.trim().isEmpty()) {
            System.out.println("[WHATSAPP] Simulating: Code " + code + " for '" + originalFilename + "' → " + whatsapp);
        }
        if (phone != null && !phone.trim().isEmpty()) {
            System.out.println("[SMS] Simulating: Code " + code + " → " + phone);
        }

        return code;
    }

    // =========================================================================
    // GROUP FILE UPLOAD (with AES-256-GCM encryption)
    // =========================================================================

    public String uploadFileForGroup(MultipartFile file, String[] emails, String whatsapp) throws Exception {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        byte[] processedData = file.getBytes();
        String contentType = file.getContentType();

        // --- Image Security ---
        if (contentType != null && contentType.startsWith("image/")) {
            System.out.println("[SECURITY] Validating group image: " + file.getOriginalFilename());
            if (!ALLOWED_IMAGE_TYPES.contains(contentType)) {
                throw new IllegalArgumentException("Unsupported image type: " + contentType);
            }
            processedData = sanitizeImage(processedData, contentType);
            System.out.println("[SECURITY] EXIF/metadata stripped from group image.");
        }

        simulateSecurityScan(file.getOriginalFilename());

        // --- AES-256-GCM Encryption ---
        System.out.println("[ENCRYPTION] Encrypting group file with AES-256-GCM...");
        byte[] encryptedData = EncryptionUtil.encrypt(processedData);
        System.out.println("[ENCRYPTION] Group file encrypted. Size: " + encryptedData.length + " bytes");

        String code = generateUniqueCode();
        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown_file";

        String allEmails = String.join(", ", emails);
        FileEntity fileEntity = new FileEntity(code, originalFilename, encryptedData, null);
        fileEntity.setRecipientEmail(allEmails);
        fileEntity.setWhatsappNumber(whatsapp);
        fileRepository.save(fileEntity);

        System.out.println("[FILE STORED] Group Code: " + code + " | Expires: " + fileEntity.getExpiresAt()
                + " | Recipients: " + allEmails);

        emailService.sendAccessCodeToMultipleWithAttachment(emails, code, originalFilename, file);

        return code;
    }

    // =========================================================================
    // FILE DOWNLOAD (with expiry check + download counter)
    // =========================================================================

    @Transactional
    public byte[] downloadFile(String code) throws Exception {
        FileEntity fileEntity = fileRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Invalid code or file not found."));

        // --- Expiry check (DISABLED FOR PERMANENT STORAGE) ---
        /*
         * if (fileEntity.isExpired()) {
         * // Delete immediately so it's cleaned up right away
         * fileRepository.delete(fileEntity);
         * throw new IllegalArgumentException(
         * "This file has expired and has been permanently deleted from the server.");
         * }
         */

        // --- AES-256-GCM Decryption ---
        System.out.println("[DECRYPTION] Decrypting file: " + fileEntity.getFileName() + " (code=" + code + ")");
        byte[] decrypted = EncryptionUtil.decrypt(fileEntity.getEncryptedData());
        System.out.println("[DECRYPTION] File decrypted successfully.");

        // --- Track download count ---
        fileEntity.setDownloadCount(fileEntity.getDownloadCount() + 1);
        fileRepository.save(fileEntity);
        System.out.println("[STATS] File '" + fileEntity.getFileName() + "' downloaded "
                + fileEntity.getDownloadCount() + " time(s).");

        return decrypted;
    }

    public String getFileName(String code) {
        return fileRepository.findByCode(code)
                .map(FileEntity::getFileName)
                .orElse("unknown_file");
    }

    public java.util.Map<String, Object> getFileStats(String code) {
        FileEntity fileEntity = fileRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("File not found for code: " + code));

        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("code", code);
        stats.put("fileName", fileEntity.getFileName());
        stats.put("downloadCount", fileEntity.getDownloadCount());
        stats.put("uploadedAt", fileEntity.getCreatedAt() != null ? fileEntity.getCreatedAt().toString() : "N/A");
        stats.put("recipientEmail", fileEntity.getRecipientEmail());
        return stats;
    }

    // =========================================================================
    // PRIVATE HELPERS
    // =========================================================================

    /**
     * Strips EXIF/GPS metadata from images by re-encoding through Java's ImageIO.
     * Java's ImageIO writes only raw pixel data — all metadata is discarded.
     */
    private byte[] sanitizeImage(byte[] imageData, String contentType) throws Exception {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageData));
        if (image == null) {
            throw new IllegalArgumentException("Invalid or corrupt image file.");
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        String formatName = contentType.split("/")[1]; // e.g. "jpeg", "png"
        // "gif" support note: ImageIO writes GIF without animation frames, use "png" as
        // fallback
        if (!ImageIO.write(image, formatName, baos)) {
            // Fallback to PNG if format not supported
            ImageIO.write(image, "png", baos);
        }
        return baos.toByteArray();
    }

    /** Simulates a server-side malware scan for demonstration. */
    private void simulateSecurityScan(String fileName) {
        System.out.println("[SCAN] Scanning '" + fileName + "' for malware...");
        System.out.println("[SCAN] CLEAN — No threats found in '" + fileName + "'");
    }

    /** Generates a cryptographically random 6-digit code using SecureRandom. */
    private String generateUniqueCode() {
        SecureRandom secureRandom = new SecureRandom();
        String code;
        do {
            // SecureRandom is cryptographically strong (vs plain Random)
            code = String.format("%06d", secureRandom.nextInt(1000000));
        } while (fileRepository.existsByCode(code));
        return code;
    }
}
