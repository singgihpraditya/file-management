package com.singgih;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        if (args.length < 4) {
            System.err.println("Usage: java -jar file-management.jar <sourceDir> <extension> <minSizeKb> <destDir>");
            System.err.println("  sourceDir   : folder to crawl (recursively)");
            System.err.println("  extension   : file extension to find, e.g. jpg or .jpg");
            System.err.println("  minSizeKb   : minimum file size in KB (inclusive)");
            System.err.println("  destDir     : destination folder");
            System.exit(1);
        }

        Path sourceDir = Paths.get(args[0]);
        String extension = args[1];
        long minSizeKb;
        Path destDir = Paths.get(args[3]);

        try {
            minSizeKb = Long.parseLong(args[2]);
            if (minSizeKb < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            System.err.println("[ERROR] minSizeKb must be a non-negative integer: " + args[2]);
            System.exit(1);
            return;
        }

        if (!Files.isDirectory(sourceDir)) {
            System.err.println("[ERROR] Source directory does not exist: " + sourceDir);
            System.exit(1);
        }

        System.out.println("Source    : " + sourceDir.toAbsolutePath());
        System.out.println("Extension : " + extension);
        System.out.println("Min size  : " + minSizeKb + " KB");
        System.out.println("Dest      : " + destDir.toAbsolutePath());
        System.out.println();

        try {
            FileCrawler crawler = new FileCrawler();
            List<Path> files = crawler.crawl(sourceDir, extension, minSizeKb);
            System.out.println("Found " + files.size() + " matching file(s).\n");

            FileCopier copier = new FileCopier();
            copier.copyAll(files, destDir);
            copier.printSummary();

        } catch (Exception e) {
            System.err.println("[ERROR] " + e.getMessage());
            System.exit(1);
        }
    }
}
