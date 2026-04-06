# File Management Project

## Project Overview
Java application for file management operations. Dijalankan sebagai executable JAR.

## Tech Stack
- **Language**: Java 17
- **Build Tool**: Maven
- **Packaging**: Fat/Uber JAR (via maven-shade-plugin, semua dependency di-bundle)
- **Dependency**: `com.drewnoakes:metadata-extractor:2.19.0` (baca EXIF)

## Project Structure
```
file-management/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/singgih/
    │   │   ├── Main.java               # Entry point: UI jika no args, CLI jika ada args
    │   │   ├── AppUI.java              # Swing UI (form, progress bar, log area)
    │   │   ├── FileCrawler.java        # Crawl folder rekursif, filter ekstensi + ukuran
    │   │   ├── ExifDateExtractor.java  # Baca tanggal dari EXIF / file system
    │   │   └── FileCopier.java         # Copy ke hierarki YYYY/MM, rename, cek duplikat
    │   └── resources/                  # Config & resource files
    └── test/
        └── java/com/singgih/           # Unit tests
```

## Key Info
- **Group ID**: `com.singgih`
- **Artifact ID**: `file-management`
- **Main Class**: `com.singgih.Main`
- **Output JAR**: `target/file-management.jar`

## Fitur Utama (File Organizer)
Crawl folder sumber, filter file berdasarkan ekstensi dan ukuran minimum, lalu copy ke folder tujuan dengan aturan:
1. **Hierarki tujuan**: `destDir/YYYY/MM/` berdasarkan tanggal file dibuat
2. **Sumber tanggal**: EXIF `DateTimeOriginal` → EXIF `DateTime` → file system date (modified jika lebih awal dari created, otherwise created)
3. **Rename**: `yyyyMMdd_HHmmss.ext` (contoh: `20240315_143022.jpg`)
4. **Duplicate check**: jika file dengan nama + ukuran sama sudah ada → skip; jika nama sama tapi isi beda → tambah suffix `_1`, `_2`, dst.

## UI (Swing)
Jalankan tanpa argumen untuk membuka GUI:
- Form input: source folder, destination folder, extension, min size KB (masing-masing dengan tombol Browse)
- Tombol **Start** (proses di background thread) dan **Clear Log**
- Progress bar dengan indikator `X / Total`
- Log area scrollable (monospaced) menampilkan tiap file yang di-copy/skip/error
- Status bar ringkasan hasil di bawah

## Cara Jalankan

### UI (tanpa argumen)
```bash
java -jar target/file-management.jar
```

### CLI
```bash
java -jar target/file-management.jar <sourceDir> <extension> <minSizeKb> <destDir>
```

**Contoh:**
```bash
java -jar target/file-management.jar D:\Photos jpg 100 D:\Sorted
```

## Common Commands

### Build
```bash
mvn package
```

### Build (skip tests)
```bash
mvn package -DskipTests
```

### Run (UI)
```bash
java -jar target/file-management.jar
```

### Run Tests
```bash
mvn test
```

### Clean
```bash
mvn clean
```

### Clean & Build
```bash
mvn clean package
```
