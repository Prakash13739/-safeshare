package com.safeshare.controller;

import com.safeshare.service.FileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
public class FileController {

    @Autowired
    private FileService fileService;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "whatsapp", required = false) String whatsapp) {
        try {
            String code = fileService.uploadFile(file, phone, email, whatsapp);
            // Calculate expiry display time (24 hours from now)
            String expiresAt = LocalDateTime.now().plusHours(24).format(FORMATTER);
            return ResponseEntity.ok(Map.of(
                    "code", code,
                    "message", "File encrypted & uploaded successfully!",
                    "expiresAt", expiresAt,
                    "encryption", "AES-256-GCM"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Upload failed: " + e.getMessage()));
        }
    }

    @PostMapping("/upload-group")
    public ResponseEntity<?> uploadFileForGroup(@RequestParam("file") MultipartFile file,
            @RequestParam("emails") String emailsCsv,
            @RequestParam(value = "whatsapp", required = false) String whatsapp) {
        try {
            String[] emails = emailsCsv.split(",");
            String code = fileService.uploadFileForGroup(file, emails, whatsapp);
            String expiresAt = LocalDateTime.now().plusHours(24).format(FORMATTER);
            return ResponseEntity.ok(Map.of(
                    "code", code,
                    "message", "File encrypted & shared with " + emails.length + " recipient(s)!",
                    "expiresAt", expiresAt,
                    "encryption", "AES-256-GCM"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Group upload failed: " + e.getMessage()));
        }
    }

    @GetMapping("/download/{code}")
    public ResponseEntity<?> downloadFile(@PathVariable String code) {
        try {
            // Get filename before decryption (it's stored in plaintext in DB)
            String fileName = fileService.getFileName(code);
            // downloadFile() checks expiry, decrypts data, and increments download counter
            byte[] fileData = fileService.downloadFile(code);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .body(fileData);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Download failed: " + e.getMessage()));
        }
    }

    @GetMapping("/stats/{code}")
    public ResponseEntity<?> getFileStats(@PathVariable String code) {
        try {
            Map<String, Object> stats = fileService.getFileStats(code);
            return ResponseEntity.ok(stats);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
