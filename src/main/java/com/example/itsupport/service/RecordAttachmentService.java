package com.example.itsupport.service;

import com.example.itsupport.model.SupportRecord;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class RecordAttachmentService {

    private static final List<String> ALLOWED_TYPES = List.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "application/pdf"
    );

    private final Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "records");

    public void storeAttachment(SupportRecord record, MultipartFile attachment) {
        if (attachment == null || attachment.isEmpty()) {
            clearAttachment(record);
            return;
        }

        String contentType = attachment.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Only JPG, PNG, WEBP, and PDF attachments are allowed.");
        }

        String originalName = attachment.getOriginalFilename();
        String extension = extractExtension(originalName);
        String storageName = UUID.randomUUID() + extension;

        try {
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(storageName);
            try (InputStream inputStream = attachment.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save attachment.", e);
        }

        record.setAttachmentOriginalName(originalName);
        record.setAttachmentStorageName(storageName);
        record.setAttachmentContentType(contentType);
    }

    public Resource loadAsResource(SupportRecord record) {
        if (record.getAttachmentStorageName() == null || record.getAttachmentStorageName().isBlank()) {
            throw new IllegalArgumentException("No attachment found for this record.");
        }
        Path path = uploadDir.resolve(record.getAttachmentStorageName());
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("Attachment file is missing.");
        }
        return new FileSystemResource(path);
    }

    public boolean hasAttachment(SupportRecord record) {
        return record.getAttachmentStorageName() != null && !record.getAttachmentStorageName().isBlank();
    }

    /**
     * Deletes the physical file from disk (if it exists) and clears the
     * three attachment fields on the record entity. The caller is responsible
     * for persisting the record afterwards.
     */
    public void deleteAttachment(SupportRecord record) {
        if (record.getAttachmentStorageName() != null && !record.getAttachmentStorageName().isBlank()) {
            try {
                Path path = uploadDir.resolve(record.getAttachmentStorageName());
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
                // Best-effort; don't fail if file already gone
            }
        }
        clearAttachment(record);
    }

    private void clearAttachment(SupportRecord record) {
        record.setAttachmentOriginalName(null);
        record.setAttachmentStorageName(null);
        record.setAttachmentContentType(null);
    }

    private String extractExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int idx = filename.lastIndexOf('.');
        if (idx < 0) {
            return "";
        }
        return filename.substring(idx);
    }
}
