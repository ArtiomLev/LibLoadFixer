package by.artiom.agent;

import java.lang.instrument.Instrumentation;

public class LibLoadFixer {
    /** Package name constant */
    public static final String PACKAGE_NAME = "LibLoadFixer";

    public static void premain(String agentArgs, Instrumentation instrumentation) {
        System.out.println(PACKAGE_NAME + " is connected!");
    }
}