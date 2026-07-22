package by.artiom.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;

public class LibRelocator {
    // ===== CONSTANTS =====

    /** Amethyst launcher data directory as default */
    private static final String DEFAULT_PARENT_DIR = "/data/data/org.angelauramc.amethyst/";
    /** Temp lib dir prefix */
    private static final String TEMP_LIB_DIR_PREFIX = "libloadfixer_libs_";

    // ===== STATE =====

    /** Temp lib dir */
    private final Path tempDir;
    /** Relocated libs cache */
    private final ConcurrentHashMap<String, String> relocatedCache = new ConcurrentHashMap<>();
    /** Blank object for multithreard sync */
    private final Object copyLock = new Object();

    // ===== FABRIC METHOD =====

    /**
     * Create `LibRelocator` object for got path or default path
     *
     * @param parentDirPath Path to parent directory
     * @return Initialised relocator object
     */
    public static LibRelocator create(String parentDirPath) {
        // Check parent dir path not null
        String parentDir;
        if (parentDirPath == null || parentDirPath.isEmpty()) {
            parentDir = DEFAULT_PARENT_DIR;
        } else {
            parentDir = parentDirPath;
        }

        // Create lib relocator
        try {
            return new LibRelocator(parentDir);
        } catch (IOException e) {
            System.err.println(LibLoadFixer.LOG_PREFIX +
                    "Cannot create relocator to '" + parentDir + "': " + e.getMessage());
            return null;
        }
    }

    // ===== CONSTRUCTOR =====

    private LibRelocator(String parentDir) throws IOException {
        Path parent = Paths.get(parentDir);

        // Create parent dir if not exists
        if (!Files.isDirectory(parent)) {
            Files.createDirectories(parent);
            System.out.println(LibLoadFixer.LOG_PREFIX +
                    "Created parent: " + parent);
        }

        this.tempDir = Files.createTempDirectory(parent, TEMP_LIB_DIR_PREFIX);
        System.out.println(LibLoadFixer.LOG_PREFIX +
                "Temp dir: " + tempDir);

        registerShutdownHook();
    }

    // ===== PUBLIC =====

    /**
     * Relocate library to alowed directory
     *
     * @param libPath Lib .so filepath
     * @return Path of library file in allowed directory
     */
    public String relocate(String libPath) {
        // Check lib path not null
        if (libPath == null || libPath.isEmpty()) return libPath;

        Path source = Paths.get(libPath);

        // Check is already in libs dir
        if (source.startsWith(tempDir)) return libPath;

        // Check file exists ans redable
        if (!Files.isRegularFile(source) || !Files.isReadable(source)) return libPath;

        // Get original lib ansolute path
        String absoluteLibPath = source.toAbsolutePath().toString();

        // Check if lib already relocated
        String cached = relocatedCache.get(absoluteLibPath);
        if (cached != null) return cached;

        // Relocate lib
        synchronized (copyLock) {
            // Re-check relocated
            cached = relocatedCache.get(absoluteLibPath);
            if (cached != null) return cached;

            try {
                Path newLibPath = relocateLib(source);
                String newPath = newLibPath.toAbsolutePath().toString();
                relocatedCache.put(absoluteLibPath, newPath);
                return newPath;
            } catch (IOException e) {
                System.err.println(LibLoadFixer.LOG_PREFIX +
                        "Copy failed for '" + libPath + "': " + e.getMessage());
                return libPath;
            }
        }
    }

    /**
     * Get temp libs dir
     *
     * @return Path of temp libs dir
     */
    public Path getTempDir() {
        return tempDir;
    }

    // ===== PRIVATE =====

    /**
     * Copy library file to allowed directory
     *
     * @param source Original lib path
     * @return Path to relocated library
     */
    private Path relocateLib(Path source) throws IOException {
        // Make target path
        Path target = tempDir.resolve(source.getFileName());
        // Copy source to target
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        // Set executable
        target.toFile().setExecutable(true);
        System.out.println(LibLoadFixer.LOG_PREFIX +
                "Relocated: " + source + " -> " + target);
        return target;
    }

    /**
     * Register temp libs dir clean on exit
     */
    private void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(this::cleanup));
    }

    // ===== TEMP CLEANUP =====

    /**
     * Delete temp folder with all files
     */
    private void cleanup() {
        // Check for dir ecxists
        if (tempDir == null || !Files.exists(tempDir)) return;

        try {
            Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            System.err.println(LibLoadFixer.LOG_PREFIX +
                                    "Cannot delete temp libs dir element: " + path);
                        }
                    });
        } catch (IOException e) {
            System.err.println(LibLoadFixer.LOG_PREFIX +
                    "Cannot walk temp libs dir");
        }
    }
}
