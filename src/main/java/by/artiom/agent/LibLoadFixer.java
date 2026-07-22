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
        // Check relocator
        if (relocator == null) return;
    }
}