package com.singgih;

import com.drew.imaging.ImageMetadataReader;
import com.drew.imaging.ImageProcessingException;
import com.drew.metadata.Directory;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.ExifSubIFDDirectory;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Set;

public class ExifDateExtractor {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".tiff", ".tif",
            ".heic", ".heif", ".cr2", ".nef", ".arw",
            ".dng", ".raw", ".gif", ".bmp", ".webp"
    );

    /**
     * Returns the creation date for a file.
     * For image files: tries EXIF DateTimeOriginal first, then EXIF DateTime.
     * Falls back to the file system creation time if EXIF is unavailable.
     */
    public LocalDateTime getCreationDate(Path file) {
        if (isImageFile(file)) {
            LocalDateTime exifDate = readExifDate(file);
            if (exifDate != null) {
                return exifDate;
            }
        }
        return readFileSystemCreationDate(file);
    }

    private boolean isImageFile(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        return IMAGE_EXTENSIONS.stream().anyMatch(name::endsWith);
    }

    private LocalDateTime readExifDate(Path file) {
        try {
            Metadata metadata = ImageMetadataReader.readMetadata(file.toFile());

            // Try ExifSubIFD (DateTimeOriginal — when the photo was taken)
            Date date = getDateFromDirectory(metadata, ExifSubIFDDirectory.class,
                    ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL);

            // Fallback: ExifIFD0 DateTime
            if (date == null) {
                date = getDateFromDirectory(metadata, ExifIFD0Directory.class,
                        ExifIFD0Directory.TAG_DATETIME);
            }

            if (date != null) {
                return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
            }
        } catch (ImageProcessingException | IOException e) {
            // Not a readable image or no EXIF — fall through to file system date
        }
        return null;
    }

    private <T extends Directory> Date getDateFromDirectory(Metadata metadata, Class<T> dirClass, int tag) {
        T directory = metadata.getFirstDirectoryOfType(dirClass);
        if (directory != null && directory.containsTag(tag)) {
            return directory.getDate(tag);
        }
        return null;
    }

    private LocalDateTime readFileSystemCreationDate(Path file) {
        try {
            BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
            LocalDateTime createdDate  = attrs.creationTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
            LocalDateTime modifiedDate = attrs.lastModifiedTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
            // Jika modified date lebih awal dari created date (misal file pernah di-copy),
            // gunakan modified date karena lebih mewakili tanggal asli file.
            return modifiedDate.isBefore(createdDate) ? modifiedDate : createdDate;
        } catch (IOException e) {
            System.err.println("[WARN] Cannot read file attributes: " + file + " - " + e.getMessage());
            return LocalDateTime.now();
        }
    }
}
