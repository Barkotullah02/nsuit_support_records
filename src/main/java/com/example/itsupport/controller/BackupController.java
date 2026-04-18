package com.example.itsupport.controller;

import com.example.itsupport.model.SupportRecord;
import com.example.itsupport.service.GoogleDriveBackupService;
import com.example.itsupport.service.DiscordBackupService;
import com.example.itsupport.service.RecordService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin/backup")
@PreAuthorize("hasAnyRole('VIEWER', 'CREATOR', 'SUPER_ADMIN')")
public class BackupController {

    private static final Logger log = LoggerFactory.getLogger(BackupController.class);

    private final GoogleDriveBackupService googleDriveBackupService;
    private final DiscordBackupService discordBackupService;

    @Value("${spring.datasource.url}")
    private String dbUrl;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    public BackupController(RecordService recordService,
                            GoogleDriveBackupService googleDriveBackupService,
                            DiscordBackupService discordBackupService) {
        this.googleDriveBackupService = googleDriveBackupService;
        this.discordBackupService = discordBackupService;
    }

    @GetMapping
    public String backupPage(Model model) {
        model.addAttribute("gdriveConfigured", googleDriveBackupService.isConfigured());
        model.addAttribute("discordConfigured", discordBackupService.isConfigured());
        return "backup/index";
    }

    @GetMapping("/csv")
    public ResponseEntity<String> exportCsv() {
        BackupFile backup = buildCsvBackup();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + backup.filename() + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(new String(backup.content(), StandardCharsets.UTF_8));
    }

    @GetMapping("/sql")
    public ResponseEntity<byte[]> exportSql() {
        BackupFile backup = buildSqlBackup();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + backup.filename() + "\"")
                .contentType(MediaType.parseMediaType("application/sql"))
                .body(backup.content());
    }

    @PostMapping("/google-drive/csv")
    public String uploadCsvToGoogleDrive(RedirectAttributes ra) {
        try {
            BackupFile backup = buildCsvBackup();
            String fileId = googleDriveBackupService.uploadFile(
                    backup.filename(), backup.content(), "text/csv");
            ra.addFlashAttribute("successMsg", "CSV backup uploaded to Google Drive successfully. File ID: " + fileId);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Could not upload CSV backup to Google Drive: " + e.getMessage());
        }
        return "redirect:/admin/backup";
    }

    @PostMapping("/google-drive/sql")
    public String uploadSqlToGoogleDrive(RedirectAttributes ra) {
        try {
            BackupFile backup = buildSqlBackup();
            String fileId = googleDriveBackupService.uploadFile(
                    backup.filename(), backup.content(), "application/sql");
            ra.addFlashAttribute("successMsg", "SQL backup uploaded to Google Drive successfully. File ID: " + fileId);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Could not upload SQL backup to Google Drive: " + e.getMessage());
        }
        return "redirect:/admin/backup";
    }

    @PostMapping("/discord/csv")
    public String uploadCsvToDiscord(RedirectAttributes ra) {
        if (!discordBackupService.isConfigured()) {
            ra.addFlashAttribute("errorMsg", "Discord backup not configured. Set backup.discord.enabled=true and webhook URL.");
            return "redirect:/admin/backup";
        }
        try {
            BackupFile backup = buildCsvBackup();
            String msg = discordBackupService.upload(backup.filename(), backup.content());
            ra.addFlashAttribute("successMsg", msg);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Discord CSV upload failed: " + e.getMessage());
        }
        return "redirect:/admin/backup";
    }

    @PostMapping("/discord/sql")
    public String uploadSqlToDiscord(RedirectAttributes ra) {
        if (!discordBackupService.isConfigured()) {
            ra.addFlashAttribute("errorMsg", "Discord backup not configured. Set backup.discord.enabled=true and webhook URL.");
            return "redirect:/admin/backup";
        }
        try {
            BackupFile backup = buildSqlBackup();
            String msg = discordBackupService.upload(backup.filename(), backup.content());
            ra.addFlashAttribute("successMsg", msg);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Discord SQL upload failed: " + e.getMessage());
        }
        return "redirect:/admin/backup";
    }

    private String extractDatabaseName(String jdbcUrl) {
        // jdbc:mysql://localhost:3306/it_support_db?params -> it_support_db
        String[] parts = jdbcUrl.split("/");
        String lastPart = parts[parts.length - 1];
        return lastPart.split("\\?")[0];
    }

    private String escapeCsv(Object value) {
        if (value == null) return "";
        String str = value.toString();
        if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
            return "\"" + str.replace("\"", "\"\"") + "\"";
        }
        return str;
    }

    private BackupFile buildCsvBackup() {
        String dbName = extractDatabaseName(dbUrl);
        StringBuilder csv = new StringBuilder();
        csv.append("# IT Support Records Full Database CSV Backup\n");
        csv.append("# Database: ").append(dbName).append("\n");
        csv.append("# Generated At: ").append(LocalDateTime.now()).append("\n\n");

        try (Connection connection = openDatabaseConnection()) {
            for (String tableName : fetchApplicationTableNames(connection, dbName)) {
                appendTableAsCsv(csv, connection, tableName);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to create CSV backup for full database: " + e.getMessage(), e);
        }

        return new BackupFile(
                buildTimestampedFilename("it_support_full_backup_", ".csv"),
                csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private BackupFile buildSqlBackup() {
        try {
            String dbName = extractDatabaseName(dbUrl);

            ProcessBuilder pb = new ProcessBuilder(
                    "mysqldump",
                    "-u", dbUsername,
                    "-p" + dbPassword,
                    dbName
            );

            Process process = pb.start();

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                StringBuilder error = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        error.append(line).append("\n");
                    }
                }
                throw new RuntimeException("mysqldump failed: " + error);
            }

            return new BackupFile(
                    buildTimestampedFilename("it_support_db_backup_", ".sql"),
                    output.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.warn("mysqldump unavailable or failed; falling back to JDBC full-database SQL export: {}", e.getMessage());
            try {
                String sqlDump = generateSqlDumpFromDatabase();
                return new BackupFile(
                        buildTimestampedFilename("it_support_db_backup_", ".sql"),
                        sqlDump.getBytes(StandardCharsets.UTF_8));
            } catch (Exception ex) {
                throw new RuntimeException("Failed to create SQL backup: " + e.getMessage() + "; Fallback also failed: " + ex.getMessage(), ex);
            }
        }
    }

    private String generateSqlDumpFromDatabase() {
        StringBuilder sql = new StringBuilder();
        String dbName = extractDatabaseName(dbUrl);

        sql.append("-- IT Support Records Database Backup\n");
        sql.append("-- Generated on ").append(LocalDateTime.now()).append("\n");
        sql.append("-- Database: ").append(dbName).append("\n\n");

        sql.append("SET FOREIGN_KEY_CHECKS=0;\n");
        sql.append("CREATE DATABASE IF NOT EXISTS `").append(dbName).append("`;\n");
        sql.append("USE `").append(dbName).append("`;\n\n");

        try (Connection connection = openDatabaseConnection()) {
            for (String tableName : fetchApplicationTableNames(connection, dbName)) {
                appendTableAsSql(sql, connection, tableName);
            }
        } catch (Exception e) {
            log.error("Error generating SQL dump: ", e);
            throw new RuntimeException("JDBC SQL export failed: " + e.getMessage(), e);
        }

        sql.append("SET FOREIGN_KEY_CHECKS=1;\n");

        return sql.toString();
    }

    private Connection openDatabaseConnection() throws Exception {
        return DriverManager.getConnection(dbUrl, dbUsername, dbPassword);
    }

    private List<String> fetchApplicationTableNames(Connection connection, String dbName) throws Exception {
        List<String> tableNames = new ArrayList<>();
        try (ResultSet tables = connection.getMetaData().getTables(dbName, null, "%", new String[]{"TABLE"})) {
            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                if (isApplicationTable(tableName)) {
                    tableNames.add(tableName);
                }
            }
        }
        return tableNames;
    }

    private boolean isApplicationTable(String tableName) {
        String lower = tableName.toLowerCase();
        return !lower.startsWith("sys")
                && !lower.startsWith("mysql")
                && !lower.startsWith("performance_schema")
                && !lower.startsWith("information_schema")
                && !lower.startsWith("pma")
                && !lower.startsWith("pma__")
                && !lower.equals("sequence");
    }

    private void appendTableAsCsv(StringBuilder csv, Connection connection, String tableName) throws Exception {
        csv.append("## TABLE: ").append(tableName).append("\n");

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM `" + tableName + "`")) {

            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            for (int i = 1; i <= columnCount; i++) {
                if (i > 1) csv.append(",");
                csv.append(escapeCsv(metaData.getColumnName(i)));
            }
            csv.append("\n");

            while (rs.next()) {
                for (int i = 1; i <= columnCount; i++) {
                    if (i > 1) csv.append(",");
                    csv.append(escapeCsv(formatCsvValue(rs.getObject(i))));
                }
                csv.append("\n");
            }
        }

        csv.append("\n");
    }

    private Object formatCsvValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof byte[] bytes) {
            return java.util.Base64.getEncoder().encodeToString(bytes);
        }
        return value;
    }

    private void appendTableAsSql(StringBuilder sql, Connection connection, String tableName) throws Exception {
        sql.append("-- --------------------------------------------------\n");
        sql.append("-- Table structure for `").append(tableName).append("`\n");
        sql.append("-- --------------------------------------------------\n");

        try (Statement stmt = connection.createStatement();
             ResultSet createRs = stmt.executeQuery("SHOW CREATE TABLE `" + tableName + "`")) {
            if (createRs.next()) {
                sql.append("DROP TABLE IF EXISTS `").append(tableName).append("`;\n");
                sql.append(createRs.getString(2)).append(";\n\n");
            }
        }

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM `" + tableName + "`")) {
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            while (rs.next()) {
                sql.append("INSERT INTO `").append(tableName).append("` (");
                for (int i = 1; i <= columnCount; i++) {
                    if (i > 1) sql.append(", ");
                    sql.append("`").append(metaData.getColumnName(i)).append("`");
                }
                sql.append(") VALUES (");

                for (int i = 1; i <= columnCount; i++) {
                    if (i > 1) sql.append(", ");
                    sql.append(toSqlLiteral(rs.getObject(i)));
                }
                sql.append(");\n");
            }
        }

        sql.append("\n");
    }

    private String toSqlLiteral(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof byte[] bytes) {
            StringBuilder hex = new StringBuilder("0x");
            for (byte b : bytes) {
                hex.append(String.format("%02X", b));
            }
            return hex.toString();
        }

        String text = String.valueOf(value)
                .replace("\\", "\\\\")
                .replace("'", "''")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
        return "'" + text + "'";
    }

    private String buildTimestampedFilename(String prefix, String extension) {
        return prefix + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + extension;
    }

    private record BackupFile(String filename, byte[] content) {}
}
