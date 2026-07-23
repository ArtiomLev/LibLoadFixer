# LibLoadFixer

A Java agent that intercepts `System.load()` and `Runtime.load()` calls,
copying `.so` libraries into the app's private data directory so Minecraft mods
with native code can work on Android launchers.

---

## How it works

Injects into `System.load(String)` and `Runtime.load(String)` via Javassist:
copies `.so` files to a temp dir under the app's data path (where Android's
linker namespace allows `dlopen`), then delegates to the original method with
the relocated path. Temp files cleaned up on JVM shutdown.

## Usage

Amethyst launcher (release):
```
-javaagent:/path/to/LibLoadFixer.jar
```

Other apps:
```
-javaagent:/path/to/LibLoadFixer.jar=/data/data/<package>
```
Where `<package>` is the app package name.

## Build

Requires Maven 3 and JDK 8+:

```
mvn package
```

The output JAR will be at `target/LibLoadFixer.jar`.
