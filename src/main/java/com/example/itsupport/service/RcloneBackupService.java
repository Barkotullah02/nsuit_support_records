package com.example.itsupport.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Uploads backup files to Google Drive (or any rclone remote) using the
 * rclone CLI.  No Google Cloud project or billing account is required —
 * rclone uses its own OAuth flow via the user's browser.
 */
@Service
public class RcloneBackupService {

    private static final Logger log = LoggerFactory.getLogger(RcloneBackupService.class);

    /** Set to true once rclone is installed and the remote is configured. */
    @Value("${backup.rclone.enabled:false}")
    private boolean enabled;

    /** Name of the rclone remote, e.g. "gdrive" (must match what was set up via rclone config). */
    @Value("${backup.rclone.remote:gdrive}")
    private String remote;

    /** Destination folder path inside the remote, e.g. "IT-Support-Backups". */
    @Value("${backup.rclone.folder:IT-Support-Backups}")
    private String folder;

    // ── Public API ────────────────────────────────────────────────────────

    /**
     * Returns true when rclone is installed, the configured remote exists,
     * and backup.rclone.enabled=true.
     */
    public boolean isConfigured() {
        return enabled && isInstalled() && isRemotePresent();
    }

    /**
     * Returns true when the rclone binary is on PATH regardless of config.
     * Used to tailor the helper message shown in the UI.
     */
    public boolean isInstalled() {
        try {
            Process p = new ProcessBuilder("rclone", "version")
                    .redirectErrorStream(true)
                    .start();
            p.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Writes {@code content} to a temp file and uses {@code rclone copyto}
     * to upload it as {@code filename} inside the configured remote folder.
     *
     * @return the full rclone destination path, e.g. "gdrive:IT-Support-Backups/backup.csv"
     */
    public String upload(String filename, byte[] content) throws IOException, InterruptedException {
        Path tempFile = Files.createTempFile("itsupport_", "_" + filename);
        try {
            Files.write(tempFile, content);

            String destination = remote + ":" + folder + "/" + filename;
            log.debug("Uploading to rclone destination: {}", destination);

            ProcessBuilder pb = new ProcessBuilder(
                    "rclone", "copyto",
                    tempFile.toString(),
                    destination
            );
            pb.redirectErrorStream(true);
            
            // Ensure HOME is set so rclone can find config file
            var env = pb.environment();
            String homeDir = System.getProperty("user.home");
            env.put("HOME", homeDir);
            log.debug("rclone HOME set to: {}", homeDir);
            
            Process process = pb.start();
            String output = new String(process.getInputStream().readAllBytes());
            int exitCode = process.waitFor();
            
            log.debug("rclone output: {}", output);
            log.debug("rclone exit code: {}", exitCode);

            if (exitCode != 0) {
                log.error("rclone failed with exit code {}: {}", exitCode, output.trim());
                throw new RuntimeException("rclone exited with code " + exitCode + ": " + output.trim());
            }

            log.info("rclone upload OK → {}", destination);
            return destination;
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    /** Checks whether the configured remote name appears in `rclone listremotes`. */
    private boolean isRemotePresent() {
        try {
            Process p = new ProcessBuilder("rclone", "listremotes")
                    .redirectErrorStream(true)
                    .start();
            String output = new String(p.getInputStream().readAllBytes());
            p.waitFor();
            return output.contains(remote + ":");
        } catch (Exception e) {
            return false;
        }
    }
}
