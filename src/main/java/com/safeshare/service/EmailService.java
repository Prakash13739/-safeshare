package com.safeshare.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Value("${spring.mail.username}")
    private String fromEmail;

    public void sendAccessCodeWithAttachment(String toEmail, String code, String fileName, MultipartFile file) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            boolean isMultipart = (file != null && !file.isEmpty());
            MimeMessageHelper helper = new MimeMessageHelper(message, isMultipart);

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("SafeShare - Secure File Transfer: " + fileName);

            StringBuilder body = new StringBuilder();
            body.append("<html><body style='font-family: Arial, sans-serif;'>");
            body.append("<div style='background-color: #f4f6f9; padding: 20px;'>");
            body.append(
                    "<div style='background-color: white; padding: 20px; border-radius: 10px; max-width: 600px; margin: auto; box-shadow: 0 4px 8px rgba(0,0,0,0.1);'>");
            body.append("<h2 style='color: #7d5fff; text-align: center;'>SafeShare Transfer</h2>");
            body.append("<p>Hello,</p>");
            body.append("<p>A secure file has been shared with you via <strong>SafeShare</strong>.</p>");
            body.append(
                    "<div style='background-color: #f0f3ff; border-left: 5px solid #7d5fff; padding: 15px; margin: 20px 0;'>");
            body.append("<p style='margin: 0;'><strong>File Name:</strong> " + fileName + "</p>");
            body.append(
                    "<p style='margin: 10px 0 0 0; font-size: 1.2em;'><strong>Access Code:</strong> <span style='color: #7d5fff; font-weight: bold;'>"
                            + code + "</span></p>");
            body.append("</div>");

            boolean attachFile = false;
            if (file != null && !file.isEmpty()) {
                // Gmail limit is 25MB (approx 26,214,400 bytes). We use a safe threshold of
                // 24MB.
                if (file.getSize() < 24 * 1024 * 1024) {
                    attachFile = true;
                    body.append("<p>The file is attached to this email for your convenience.</p>");
                } else {
                    body.append(
                            "<p style='color: #e67e22;'><strong>Note:</strong> The file is too large to attach via email (>25MB). Please use the access code to download it directly from the SafeShare app.</p>");
                }
            }

            body.append("<p>This file will remain available for <strong>24 hours</strong>.</p>");
            body.append("<hr style='border: 0; border-top: 1px solid #eee; margin: 20px 0;'>");
            body.append(
                    "<p style='font-size: 0.8em; color: #888; text-align: center;'>SafeShare - Secure, Encrypted, & Anonymous</p>");
            body.append("</div></div></body></html>");

            helper.setText(body.toString(), true); // true = HTML

            if (attachFile) {
                helper.addAttachment(fileName, new ByteArrayResource(file.getBytes()));
            }

            mailSender.send(message);
            System.out.println("EMAIL SENT to " + toEmail + " [Attachment: " + attachFile + "]");
        } catch (Exception e) {
            System.err.println("FAILED to send email: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void sendAccessCodeToMultipleWithAttachment(String[] emails, String code, String fileName,
            MultipartFile file) {
        for (String email : emails) {
            String trimmed = email.trim();
            if (!trimmed.isEmpty()) {
                sendAccessCodeWithAttachment(trimmed, code, fileName, file);
            }
        }
    }
}
