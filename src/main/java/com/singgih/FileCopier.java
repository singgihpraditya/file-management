package com.singgih;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class FileCopier {

    private static final DateTimeFormatter FOLDER_YEAR  = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter FOLDER_MONTH = DateTimeFormatter.ofPattern("MM");
    private static final DateTimeFormatter FILE_NAME    = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final ExifDateExtractor dateExtractor = new ExifDateExtractor();

    private int copied  = 0;
    private int skipped = 0;
    private int errors  = 0;

    /**
     * Copy each file in {@code files} to {@code destDir}, organising them into
     * {@code destDir/YYYY/MM/} sub-folders and renaming to {@code yyyyMMdd_HHmmss[_N].ext}.
     */
    public void copyAll(List<Path> files, Path destDir) {
        for (Path source : files) {
            try {
                copyOne(source, destDir);
            } catch (IOException e) {
                System.err.println("[ERROR] Failed to copy " + source + ": " + e.getMessage());
                errors++;
            }
        }
    }

    private void copyOne(Path source, Path destDir) throws IOException {
        LocalDateTime date = dateExtractor.getCreationDate(source);

        Path targetFolder = destDir
                .resolve(FOLDER_YEAR.format(date))
                .resolve(FOLDER_MONTH.format(date));

        Files.createDirectories(targetFolder);

        String extension = getExtension(source);
        String baseName  = FILE_NAME.format(date);
        Path targetPath  = resolveUniqueTarget(targetFolder, baseName, extension, source);

        if (targetPath == null) {
            System.out.println("[SKIP]  " + source.getFileName() + " -> already exists");
            skipped++;
            return;
        }

        Files.copy(source, targetPath, StandardCopyOption.COPY_ATTRIBUTES);
        System.out.println("[COPY]  " + source + " -> " + targetPath);
        copied++;
    }

    /**
     * Returns the destination path to use for the file, handling name collisions.
     *
     * <ul>
     *   <li>If {@code baseName.ext} does not exist → use it.</li>
     *   <li>If it exists and same size → duplicate, return {@code null} (skip).</li>
     *   <li>If it exists but different size → try {@code baseName_1.ext}, {@code baseName_2.ext}, …</li>
     * </ul>
     */
    private Path resolveUniqueTarget(Path folder, String baseName, String extension, Path source) throws IOException {
        Path candidate = folder.resolve(baseName + extension);

        if (!Files.exists(candidate)) {
            return candidate;
        }

        // Existing file with same size → treat as duplicate, skip
        if (Files.size(candidate) == Files.size(source)) {
            return null;
        }

        // Different content — find a free numbered suffix
        for (int i = 1; i <= 9999; i++) {
            Path numbered = folder.resolve(baseName + "_" + i + extension);
            if (!Files.exists(numbered)) {
                return numbered;
            }
            if (Files.size(numbered) == Files.size(source)) {
                return null; // Already copied under this suffix
            }
        }

        throw new IOException("Could not find a unique name for " + baseName + extension);
    }

    private String getExtension(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot).toLowerCase() : "";
    }

    public void printSummary() {
        System.out.println("\n--- Summary ---");
        System.out.println("Copied : " + copied);
        System.out.println("Skipped: " + skipped);
        System.out.println("Errors : " + errors);
    }
}
