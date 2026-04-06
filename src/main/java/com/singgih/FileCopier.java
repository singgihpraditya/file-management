package com.singgih;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class FileCopier {

    private static final DateTimeFormatter FOLDER_YEAR  = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter FOLDER_MONTH = DateTimeFormatter.ofPattern("MM");
    private static final DateTimeFormatter FILE_NAME    = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final ExifDateExtractor dateExtractor = new ExifDateExtractor();
    private final Consumer<String> logger;
    private final BiConsumer<Integer, Integer> progressListener; // (current, total)

    private int copied  = 0;
    private int skipped = 0;
    private int errors  = 0;

    public FileCopier() {
        this(System.out::println, null);
    }

    public FileCopier(Consumer<String> logger, BiConsumer<Integer, Integer> progressListener) {
        this.logger           = logger != null ? logger : System.out::println;
        this.progressListener = progressListener;
    }

    /**
     * Copy each file in {@code files} to {@code destDir}, organising them into
     * {@code destDir/YYYY/MM/} sub-folders and renaming to {@code yyyyMMdd_HHmmss[_N].ext}.
     */
    public void copyAll(List<Path> files, Path destDir) {
        int total = files.size();
        int current = 0;
        for (Path source : files) {
            try {
                copyOne(source, destDir);
            } catch (IOException e) {
                logger.accept("[ERROR] Failed to copy " + source + ": " + e.getMessage());
                errors++;
            }
            current++;
            if (progressListener != null) {
                progressListener.accept(current, total);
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
            logger.accept("[SKIP]  " + source.getFileName() + " -> already exists");
            skipped++;
            return;
        }

        Files.copy(source, targetPath, StandardCopyOption.COPY_ATTRIBUTES);
        logger.accept("[COPY]  " + source.getFileName() + " -> " + targetPath);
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

        if (Files.size(candidate) == Files.size(source)) {
            return null;
        }

        for (int i = 1; i <= 9999; i++) {
            Path numbered = folder.resolve(baseName + "_" + i + extension);
            if (!Files.exists(numbered)) {
                return numbered;
            }
            if (Files.size(numbered) == Files.size(source)) {
                return null;
            }
        }

        throw new IOException("Could not find a unique name for " + baseName + extension);
    }

    private String getExtension(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot).toLowerCase() : "";
    }

    public int getCopied()  { return copied; }
    public int getSkipped() { return skipped; }
    public int getErrors()  { return errors; }

    public void printSummary() {
        logger.accept("\n--- Summary ---");
        logger.accept("Copied : " + copied);
        logger.accept("Skipped: " + skipped);
        logger.accept("Errors : " + errors);
    }
}
