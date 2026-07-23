package by.artiom.agent;

import javassist.*;
import javassist.expr.ExprEditor;
import javassist.expr.MethodCall;

import java.io.ByteArrayInputStream;
import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;

public class LoadHookTransformer implements ClassFileTransformer {
    /**
     * Check for should skip class with no modifying
     */
    private static boolean shouldSkip(String className) {
        if (className == null) return true;
        return className.startsWith("java/")
                || className.startsWith("javax/")
                || className.startsWith("sun/")
                || className.startsWith("jdk/")
                || className.startsWith("com/sun/")
                || className.startsWith("javassist/")
                || className.startsWith("by/artiom/agent/");
    }

    @Override
    public byte[] transform(
            ClassLoader loader,
            String className,
            Class<?> classBeingRedefined,
            ProtectionDomain protectionDomain,
            byte[] classfileBuffer
    ) {
        // Check for skip class
        if (shouldSkip(className)) return null;

        try {
            // Javassist class pool
            ClassPool pool = ClassPool.getDefault();

            if (loader != null)
                pool.insertClassPath(new LoaderClassPath(loader));

            // Parse and decompile class
            CtClass ctClass = pool.makeClass(new ByteArrayInputStream(classfileBuffer));

            // Modified state flag
            final boolean[] modified = {false};

            // Process class methods
            for (CtMethod method : ctClass.getDeclaredMethods()) {
                // Skip if empty
                if (method.isEmpty()) continue;

                method.instrument(new ExprEditor() {
                    @Override
                    public void edit(MethodCall methodCall) throws CannotCompileException {
                        if (methodCall.getMethodName().equals("load")
                            && (methodCall.getClassName().equals("java.lang.System")
                                || methodCall.getClassName().equals("java.lang.Runtime"))) {

                            methodCall.replace(
                                "{ String relocatedPath = $1;"
                                + "  try {"
                                + "    relocatedPath = (String) Class"
                                + "      .forName(\"by.artiom.agent.LibLoadFixer\","
                                + "               true, ClassLoader.getSystemClassLoader())"
                                + "      .getMethod(\"hookLoad\","
                                + "                 new Class[] { String.class })"
                                + "      .invoke(null, new Object[] { $1 });"
                                + "  } catch (Exception e) {"
                                + "    System.err.println(\"" + LibLoadFixer.LOG_PREFIX + "Reflection error: \" + e);"
                                + "  }"
                                + "  System.load(relocatedPath); }"
                            );

                            modified[0] = true;
                        }
                    }
                });
            }

            if (modified[0]) {
                String dotedClassName = className.replace('/', '.');
                System.out.println(LibLoadFixer.LOG_PREFIX +
                        "Patched class '" + dotedClassName + "'");
                return ctClass.toBytecode();
            }


        } catch (Exception e) {
            System.err.println(LibLoadFixer.LOG_PREFIX +
                    "Error patching class '" + className + "': " + e.getMessage());
        }

        return null;
    }
}
