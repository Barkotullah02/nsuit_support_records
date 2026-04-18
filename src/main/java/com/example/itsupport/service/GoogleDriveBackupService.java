package com.example.itsupport.service;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.ByteArrayContent;
import com.google.api.client.http.HttpRequestInitializer;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.util.Collections;

@Service
public class GoogleDriveBackupService {

    private final boolean enabled;
    private final String credentialsPath;
    private final String folderId;
    private final String applicationName;

    public GoogleDriveBackupService(@Value("${backup.gdrive.enabled:false}") boolean enabled,
                                    @Value("${backup.gdrive.credentials-path:}") String credentialsPath,
                                    @Value("${backup.gdrive.folder-id:}") String folderId,
                                    @Value("${backup.gdrive.application-name:IT Support Records Backup}") String applicationName) {
        this.enabled = enabled;
        this.credentialsPath = credentialsPath;
        this.folderId = folderId;
        this.applicationName = applicationName;
    }

    public boolean isConfigured() {
        return enabled && credentialsPath != null && !credentialsPath.isBlank()
                && folderId != null && !folderId.isBlank();
    }

    public String uploadFile(String filename, byte[] content, String mimeType) {
        if (!isConfigured()) {
            throw new IllegalStateException("Google Drive backup is not configured.");
        }

        try {
            Drive drive = buildDriveClient();

            File metadata = new File();
            metadata.setName(filename);
            metadata.setParents(Collections.singletonList(folderId));

            ByteArrayContent mediaContent = new ByteArrayContent(mimeType, content);
            File uploaded = drive.files()
                    .create(metadata, mediaContent)
                    .setFields("id")
                    .execute();

            return uploaded.getId();
        } catch (IOException | GeneralSecurityException e) {
            throw new RuntimeException("Google Drive upload failed: " + e.getMessage(), e);
        }
    }

    private Drive buildDriveClient() throws IOException, GeneralSecurityException {
        try (InputStream inputStream = new FileInputStream(credentialsPath)) {
            GoogleCredentials credentials = GoogleCredentials.fromStream(inputStream)
                    .createScoped(Collections.singleton(DriveScopes.DRIVE_FILE));

            HttpRequestInitializer requestInitializer = new HttpCredentialsAdapter(credentials);

            return new Drive.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    JacksonFactory.getDefaultInstance(),
                    requestInitializer)
                    .setApplicationName(applicationName)
                    .build();
        }
    }
}