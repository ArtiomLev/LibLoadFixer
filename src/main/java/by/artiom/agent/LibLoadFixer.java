package by.artiom.agent;

import java.lang.instrument.Instrumentation;

public class LibLoadFixer {
    // ===== PUBLIC CONSTANTS =====

    /** Package name */
    public static final String PACKAGE_NAME = "LibLoadFixer";
    /** Log messages prefix */
    public static final String LOG_PREFIX = "["+LibLoadFixer.PACKAGE_NAME+"] ";

    // ===== OBJECTS =====

    static LibRelocator relocator;

    // ===== PREMAIN =====

    public static void premain(String agentArgs, Instrumentation instrumentation) {
        System.out.println(PACKAGE_NAME + " is connected!");

        System.out.println(LOG_PREFIX + "Initializing lib relocator...");

        // Create relocator
        relocator = LibRelocator.create(agentArgs);
        if (relocator == null) return;

        // Registed transformer
        instrumentation.addTransformer(new LoadHookTransformer());
        System.out.println(LOG_PREFIX + "Transformer registered!");
    }

    // ===== LIB LOAD HOOK =====

    /**
     * Method for injection to bytecode of library load method
     * @param libPath Loading library path
     * @return Path to library in allowed directory
     */
    public static String hookLoad(String libPath) {
        if (relocator == null) return libPath;
        return relocator.relocate(libPath);
    }
}