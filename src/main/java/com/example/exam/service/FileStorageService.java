package com.example.exam.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path fileStorageLocation;

    // Get the upload directory path from application.properties
    public FileStorageService(@Value("${file.upload-dir}") String uploadDir) {
        this.fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();

        // Create the directory if it doesn't exist
        try {
            Files.createDirectories(this.fileStorageLocation);
        } catch (Exception ex) {
            throw new RuntimeException("Could not create the directory where the uploaded files will be stored.", ex);
        }
    }

    /**
     * Saves a file to the storage directory
     *
     * @param file The file to save
     * @return The relative path to the saved file (e.g., "/uploads/filename.jpg")
     */
    public String saveFile(MultipartFile file) {
        if (file.isEmpty()) {
            return null;
        }

        // Generate a unique filename to prevent conflicts
        String originalFileName = StringUtils.cleanPath(file.getOriginalFilename());
        String fileExtension = "";
        try {
            fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
        } catch (Exception e) {
            // No file extension
        }
        String uniqueFileName = UUID.randomUUID().toString() + fileExtension;

        try {
            // Check for invalid characters
            if (uniqueFileName.contains("..")) {
                throw new RuntimeException("Sorry! Filename contains invalid path sequence " + uniqueFileName);
            }

            // Copy file to the target location
            Path targetLocation = this.fileStorageLocation.resolve(uniqueFileName);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            }

            // Return the *web-accessible* path
            return "/uploads/" + uniqueFileName;

        } catch (IOException ex) {
            throw new RuntimeException("Could not store file " + uniqueFileName + ". Please try again!", ex);
        }
    }

    public String saveBase64Image(String dataUrl, String prefix) {
        if (dataUrl == null || dataUrl.isBlank()) {
            return null;
        }

        String base64Payload = dataUrl;
        String extension = ".png";
        int commaIndex = dataUrl.indexOf(',');
        if (commaIndex >= 0) {
            String metadata = dataUrl.substring(0, commaIndex);
            base64Payload = dataUrl.substring(commaIndex + 1);
            if (metadata.contains("image/jpeg")) {
                extension = ".jpg";
            }
        }

        byte[] decodedBytes = Base64.getDecoder().decode(base64Payload);
        String uniqueFileName = prefix + "-" + UUID.randomUUID() + extension;

        try {
            Path targetLocation = this.fileStorageLocation.resolve(uniqueFileName);
            Files.write(targetLocation, decodedBytes);
            return "/uploads/" + uniqueFileName;
        } catch (IOException ex) {
            throw new RuntimeException("Could not store image " + uniqueFileName + ".", ex);
        }
    }
}
