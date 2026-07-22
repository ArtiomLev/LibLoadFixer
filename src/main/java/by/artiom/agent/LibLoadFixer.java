package by.artiom.agent;

import java.lang.instrument.Instrumentation;

public class LibLoadFixer {
    public static void premain(String agentArgs, Instrumentation instrumentation) {
        System.out.println("LibLoadFixer is connected!");
    }
}