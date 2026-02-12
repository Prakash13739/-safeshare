package com.safeshare.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "files")
public class FileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 6)
    private String code;

    @Column(nullable = false)
    private String fileName;

    @Lob
    @Column(columnDefinition = "BLOB", nullable = false)
    private byte[] encryptedData;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    // Optional: add expiration time if we want to delete old files automatically
    private LocalDateTime expiresAt;

    private String recipientPhoneNumber;

    private String recipientEmail;

    private String whatsappNumber;

    public FileEntity() {
    }

    public FileEntity(String code, String fileName, byte[] encryptedData, String recipientPhoneNumber) {
        this.code = code;
        this.fileName = fileName;
        this.encryptedData = encryptedData;
        this.createdAt = LocalDateTime.now();
        // Set expiry for 24 hours by default
        this.expiresAt = LocalDateTime.now().plusHours(24);
        this.recipientPhoneNumber = recipientPhoneNumber;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public byte[] getEncryptedData() {
        return encryptedData;
    }

    public void setEncryptedData(byte[] encryptedData) {
        this.encryptedData = encryptedData;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getRecipientPhoneNumber() {
        return recipientPhoneNumber;
    }

    public void setRecipientPhoneNumber(String recipientPhoneNumber) {
        this.recipientPhoneNumber = recipientPhoneNumber;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public void setRecipientEmail(String recipientEmail) {
        this.recipientEmail = recipientEmail;
    }

    public String getWhatsappNumber() {
        return whatsappNumber;
    }

    public void setWhatsappNumber(String whatsappNumber) {
        this.whatsappNumber = whatsappNumber;
    }
}
