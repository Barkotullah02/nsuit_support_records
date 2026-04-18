package com.example.itsupport.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Uploads backup files to a Discord channel via webhook.
 * <p>
 * This service uses Discord Webhooks to send file attachments to a designated
 * Discord channel. No bot token or OAuth is required—only a webhook URL.
 * <p>
 * To set up:
 * 1. Create a Discord server and channel (e.g., #backups)
 * 2. Right-click the channel → Integrations → Webhooks → Create Webhook
 * 3. Copy the webhook URL and set it in application.properties as backup.discord.webhook-url
 */
@Service
public class DiscordBackupService {

    private static final Logger log = LoggerFactory.getLogger(DiscordBackupService.class);

    @Value("${backup.discord.enabled:false}")
    private boolean enabled;

    @Value("${backup.discord.webhook-url:}")
    private String webhookUrl;

    @Value("${spring.application.name:IT Support Records}")
    private String appName;

    // ── Public API ────────────────────────────────────────────────────────

    /**
     * Returns true when Discord backup is enabled and webhook URL is configured.
     */
    public boolean isConfigured() {
        return enabled && webhookUrl != null && !webhookUrl.isBlank();
    }

    /**
     * Uploads a backup file to Discord via webhook.
     *
     * @param filename The name of the file (e.g., "backup_2026-03-10.sql")
     * @param content  The file content (bytes)
     * @return A message confirming the upload
     * @throws IOException          If network request fails
     * @throws InterruptedException If request is interrupted
     */
    public String upload(String filename, byte[] content) throws IOException, InterruptedException {
        if (!isConfigured()) {
            throw new RuntimeException("Discord backup not configured. Set backup.discord.enabled=true and backup.discord.webhook-url");
        }

        log.debug("Uploading to Discord: {} ({} bytes)", filename, content.length);

        // Build multipart form data for file upload
        String boundary = UUID.randomUUID().toString();
        byte[] body = buildMultipartBody(filename, content, boundary);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(webhookUrl + "?wait=true"))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .timeout(java.time.Duration.ofSeconds(30))
                .build();

        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 400) {
            String error = "Discord webhook failed with status " + response.statusCode() + ": " + response.body();
            log.error(error);
            throw new RuntimeException(error);
        }

        log.info("Discord backup uploaded successfully: {}", filename);
        return "✅ Backup uploaded to Discord: " + filename;
    }

    // ── Helper Methods ────────────────────────────────────────────────────

    /**
     * Builds multipart/form-data body for file upload.
     * Discord webhooks use multipart form data with the file in the "files[0]" field.
     * See: https://discord.com/developers/docs/reference#uploading-files
     */
    private byte[] buildMultipartBody(String filename, byte[] fileContent, String boundary) throws IOException {
        StringBuilder sb = new StringBuilder();

        // Payload JSON (message metadata)
        sb.append("--").append(boundary).append("\r\n");
        sb.append("Content-Disposition: form-data; name=\"payload_json\"\r\n\r\n");
        String payload = buildPayloadJson(filename);
        sb.append(payload).append("\r\n");

        // File content
        sb.append("--").append(boundary).append("\r\n");
        sb.append("Content-Disposition: form-data; name=\"files[0]\"; filename=\"").append(filename).append("\"\r\n");
        
        // Set appropriate Content-Type based on file extension
        String contentType = "application/octet-stream";
        if (filename.endsWith(".csv")) {
            contentType = "text/csv; charset=utf-8";
        } else if (filename.endsWith(".sql")) {
            contentType = "text/plain; charset=utf-8";
        } else if (filename.endsWith(".json")) {
            contentType = "application/json; charset=utf-8";
        }
        sb.append("Content-Type: ").append(contentType).append("\r\n\r\n");

        // Combine header + file + footer
        byte[] header = sb.toString().getBytes(StandardCharsets.UTF_8);
        String footer = "\r\n--" + boundary + "--\r\n";
        byte[] footerBytes = footer.getBytes(StandardCharsets.UTF_8);

        byte[] result = new byte[header.length + fileContent.length + footerBytes.length];
        System.arraycopy(header, 0, result, 0, header.length);
        System.arraycopy(fileContent, 0, result, header.length, fileContent.length);
        System.arraycopy(footerBytes, 0, result, header.length + fileContent.length, footerBytes.length);

        return result;
    }

    /**
     * Builds the JSON payload for the Discord message.
     */
    private String buildPayloadJson(String filename) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return "{"
                + "\"content\": \"📦 **Database Backup**\\n"
                + "**File:** `" + filename + "`\\n"
                + "**App:** " + appName + "\\n"
                + "**Time:** " + timestamp + "\""
                + "}";
    }
}
