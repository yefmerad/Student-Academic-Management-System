package sams.storage;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import sams.service.Log;

public class DataStorage {

    private static final String DATA_DIR_PROPERTY = "sams.data.dir";
    private static final String LEGACY_DIRECTORY = "data";

    private static Path resolvedDataDirectory;

    private DataStorage() {
    }

    /**
     * Returns one consistent application data directory.
     * Priority:
     * 1. -Dsams.data.dir=<path> (used for tests or custom installs)
     * 2. <user.home>/.sams/data
     * On first use, existing data from the legacy relative ./data folder is
     * copied to the new location so existing records are preserved.
     */
    public static synchronized Path getDataDirectory() {

        if (resolvedDataDirectory != null) {
            return resolvedDataDirectory;
        }

        String override = System.getProperty(DATA_DIR_PROPERTY);

        if (override != null && !override.trim().isEmpty()) {
            resolvedDataDirectory = Paths.get(override.trim()).toAbsolutePath();
            ensureDirectory(resolvedDataDirectory);
            return resolvedDataDirectory;
        }

        Path homeDirectory = Paths.get(
                System.getProperty("user.home", "."),
                ".sams",
                "data"
        ).toAbsolutePath();

        Path legacyDirectory = Paths.get(LEGACY_DIRECTORY).toAbsolutePath();

        if (!Files.isDirectory(homeDirectory)
                && Files.isDirectory(legacyDirectory)) {
            copyDirectory(legacyDirectory, homeDirectory);
        }

        ensureDirectory(homeDirectory);
        resolvedDataDirectory = homeDirectory;
        return resolvedDataDirectory;
    }

    /**
     * Resolves a path inside the application data directory.
     */
    public static Path resolve(String... parts) {

        Path path = getDataDirectory();

        if (parts != null) {
            for (String part : parts) {
                if (part != null && !part.isEmpty()) {
                    path = path.resolve(part);
                }
            }
        }

        return path;
    }

    /**
     * Resolves and creates a sub-directory inside the data directory.
     */
    public static Path getSubdirectory(String... parts) {

        Path path = resolve(parts);
        ensureDirectory(path);
        return path;
    }

    private static void ensureDirectory(Path directory) {
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            throw new RuntimeException(
                    "Could not create data directory: " + directory, exception);
        }
    }

    private static void copyDirectory(Path source, Path target) {

        try {
            Files.createDirectories(target);

            try (DirectoryStream<Path> stream = Files.newDirectoryStream(source)) {
                for (Path entry : stream) {
                    Path destination = target.resolve(entry.getFileName().toString());

                    if (Files.isDirectory(entry)) {
                        copyDirectory(entry, destination);
                    } else if (!Files.exists(destination)) {
                        Files.copy(entry, destination, StandardCopyOption.COPY_ATTRIBUTES);
                    }
                }
            }
        } catch (IOException exception) {
            throw new RuntimeException(
                    "Could not migrate legacy data folder to " + target,
                    exception
            );
        }
    }

    public static void saveData(Object data, String fileName) {

        if (data == null || fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("Data and filename are required");
        }

        Path directory = getDataDirectory();
        Path target = directory.resolve(fileName);
        Path temporary = directory.resolve(fileName + ".tmp");

        try {
            try (ObjectOutputStream output = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(
                            temporary,
                            StandardOpenOption.CREATE,
                            StandardOpenOption.TRUNCATE_EXISTING,
                            StandardOpenOption.WRITE)))) {

                output.writeObject(data);
                output.flush();
            }

            try {
                Files.move(
                        temporary,
                        target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(
                        temporary,
                        target,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } catch (IOException exception) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // Keep the original error.
            }
            throw new RuntimeException("Failed to save data: " + fileName, exception);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T loadData(String fileName) {

        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("Filename is required");
        }

        Path file = getDataDirectory().resolve(fileName);

        if (!Files.exists(file)) {
            return null;
        }

        try (ObjectInputStream input = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(file)))) {

            Object data = input.readObject();
            return (T) data;

        } catch (IOException | ClassNotFoundException exception) {

            // Keep the unreadable file as a backup so it is never overwritten
            // silently. The caller starts with an empty collection.
            Path backup = backupCorruptedFile(file);

            Log.warn("Could not load data file " + fileName
                    + ". A backup was kept at " + backup
                    + ". The application will start with empty data for this file.");

            return null;
        }
    }

    /**
     * Reports whether a data file exists without creating anything.
     */
    public static boolean dataFileExists(String fileName) {
        return fileName != null && Files.exists(getDataDirectory().resolve(fileName));
    }

    private static Path backupCorruptedFile(Path file) {

        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));

        Path backup = file.resolveSibling(
                file.getFileName().toString() + ".corrupt-" + timestamp + ".bak"
        );

        try {
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            return backup;
        } catch (IOException exception) {
            return file;
        }
    }
}
