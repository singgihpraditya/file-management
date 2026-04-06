package com.singgih;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class FileCrawler {

    /**
     * Crawl {@code sourceDir} recursively, matching files against a single extension.
     * Pass {@code "*"} to match all extensions.
     */
    public List<Path> crawl(Path sourceDir, String extension, long minSizeKb) throws IOException {
        return crawl(sourceDir, Set.of(extension), minSizeKb);
    }

    /**
     * Crawl {@code sourceDir} recursively, matching files against any of the given extensions.
     * Pass a set containing {@code "*"} to match all extensions.
     */
    public List<Path> crawl(Path sourceDir, Collection<String> extensions, long minSizeKb) throws IOException {
        Set<String> normalized = extensions.stream()
                .map(this::normalizeExtension)
                .collect(Collectors.toSet());
        boolean matchAll = normalized.contains("*");
        long minSizeBytes = minSizeKb * 1024;
        List<Path> result = new ArrayList<>();

        Files.walkFileTree(sourceDir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile()
                        && (matchAll || hasAnyExtension(file, normalized))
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
        if (ext == null || ext.isBlank() || ext.equals("*")) return "*";
        return ext.startsWith(".") ? ext.toLowerCase() : "." + ext.toLowerCase();
    }

    private boolean hasAnyExtension(Path file, Set<String> normalizedExts) {
        String name = file.getFileName().toString().toLowerCase();
        return normalizedExts.stream().anyMatch(name::endsWith);
    }
}
