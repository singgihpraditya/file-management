package com.singgih;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

public class FileCrawler {

    /**
     * Crawl {@code sourceDir} recursively and return all files that match the
     * given extension and have a size >= {@code minSizeKb} kilobytes.
     *
     * @param sourceDir  root directory to crawl
     * @param extension  file extension to match (with or without leading dot, case-insensitive)
     * @param minSizeKb  minimum file size in KB (inclusive)
     * @return list of matching file paths
     */
    public List<Path> crawl(Path sourceDir, String extension, long minSizeKb) throws IOException {
        String normalizedExt = normalizeExtension(extension);
        long minSizeBytes = minSizeKb * 1024;
        List<Path> result = new ArrayList<>();

        Files.walkFileTree(sourceDir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile()
                        && hasExtension(file, normalizedExt)
                        && attrs.size() >= minSizeBytes) {
                    result.add(file);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                System.err.println("[WARN] Cannot access file: " + file + " - " + exc.getMessage());
                return FileVisitResult.CONTINUE;
            }
        });

        return result;
    }

    private String normalizeExtension(String ext) {
        if (ext == null || ext.isBlank()) return "";
        return ext.startsWith(".") ? ext.toLowerCase() : "." + ext.toLowerCase();
    }

    private boolean hasExtension(Path file, String normalizedExt) {
        if (normalizedExt.isEmpty()) return true;
        return file.getFileName().toString().toLowerCase().endsWith(normalizedExt);
    }
}
