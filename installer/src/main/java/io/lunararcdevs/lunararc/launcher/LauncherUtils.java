package io.lunararcdevs.lunararc.launcher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

public class LauncherUtils {
    public static String requireVersion(java.util.Properties versions, String key) {
        String value = versions.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing launcher version property: " + key);
        }
        return value;
    }

    public static String getJavaExecutable() {
        String javaHome = System.getProperty("java.home");
        String os = System.getProperty("os.name").toLowerCase();
        boolean isWindows = os.contains("win");

        Path javaPath = Paths.get(javaHome, "bin", isWindows ? "java.exe" : "java");
        if (Files.exists(javaPath)) {
            return javaPath.toAbsolutePath().toString();
        }
        return "java";
    }
    public static void ensureUtf8Console() {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) return;
        try {
            new ProcessBuilder("cmd.exe", "/c", "chcp", "65001")
                    .redirectInput(ProcessBuilder.Redirect.INHERIT)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start().waitFor();
        } catch (Exception ignored) {
        }
    }

    public static java.util.List<String> inheritedJvmArguments(String... ownProperties) {
        java.util.Set<String> owned = new java.util.HashSet<>(java.util.Arrays.asList(ownProperties));
        java.util.List<String> inherited = new java.util.ArrayList<>();
        java.util.List<String> arguments;
        try {
            arguments = java.lang.management.ManagementFactory.getRuntimeMXBean().getInputArguments();
        } catch (Throwable unavailable) {
            // No management bean (a stripped or restricted runtime). Better to launch with the
            // defaults than not at all.
            return inherited;
        }

        for (String argument : arguments) {
            if (argument == null || argument.isBlank()) continue;
            if (argument.startsWith("-javaagent") || argument.startsWith("-agentpath")
                    || argument.startsWith("-agentlib")) {
                continue;
            }
            if (argument.equals("-p") || argument.startsWith("--module-path")
                    || argument.startsWith("--add-opens") || argument.startsWith("--add-exports")
                    || argument.startsWith("--add-modules") || argument.startsWith("--patch-module")) {
                continue;
            }
            if (argument.startsWith("-D")) {
                String body = argument.substring(2);
                int equals = body.indexOf('=');
                String key = equals > 0 ? body.substring(0, equals) : body;
                if (owned.contains(key)) continue;
            } else if (!argument.startsWith("-X")) {
                // Anything else is a launcher-specific or unrecognised flag; passing it on is more
                // likely to stop the server booting than to help.
                continue;
            }
            inherited.add(argument);
        }
        return inherited;
    }

    public static boolean needsHeapRelaunch() {
        for (String argument : inheritedJvmArguments()) {
            if (isHeapArgument(argument)) return false;
        }
        return defaultMaxHeapArgument() != null;
    }

    private static boolean isHeapArgument(String argument) {
        return argument.startsWith("-Xmx") || argument.startsWith("-XX:MaxHeapSize")
                || argument.startsWith("-XX:MaxRAMPercentage") || argument.startsWith("-XX:MaxRAMFraction");
    }

    public static void applyInProcessDefaults() {
        if (System.getProperty("log4j2.StatusLogger.level") == null) {
            System.setProperty("log4j2.StatusLogger.level", "ERROR");
        }
        if (System.getProperty("stdout.encoding") != null || System.getProperty("file.encoding") != null) return;
        if (!java.nio.charset.StandardCharsets.UTF_8.equals(System.out.charset())) {
            System.setOut(new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (!java.nio.charset.StandardCharsets.UTF_8.equals(System.err.charset())) {
            System.setErr(new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.err), true, java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    private static final long LUNARARC_GIB = 1024L * 1024L * 1024L;

    public static java.util.List<String> serverJvmArguments(String... ownProperties) {
        java.util.List<String> arguments = new java.util.ArrayList<>(inheritedJvmArguments(ownProperties));
        addDefaultEncoding(arguments);
        addDefaultStatusLoggerLevel(arguments);

        for (String argument : arguments) {
            if (isHeapArgument(argument)) return arguments;
        }

        String heap = defaultMaxHeapArgument();
        if (heap == null) {
            System.out.println("[LunarArc] No maximum heap was given and this machine is too small to"
                    + " improve on the JVM's own default. Start LunarArc as"
                    + " java -Xmx<size> -jar <jar> to choose one.");
            return arguments;
        }

        arguments.add(heap);
        System.out.println("[LunarArc] No maximum heap was given, so the server will run with "
                + heap.substring("-Xmx".length()) + ". A modded server that runs out of heap dies with"
                + " \"java.lang.OutOfMemoryError: Java heap space\"; to choose your own, start LunarArc"
                + " as java -Xmx6G -jar <jar>.");
        return arguments;
    }

    private static void addDefaultEncoding(java.util.List<String> arguments) {
        for (String argument : arguments) {
            if (argument.startsWith("-Dstdout.encoding=") || argument.startsWith("-Dfile.encoding=")) return;
        }
        arguments.add("-Dstdout.encoding=UTF-8");
        arguments.add("-Dstderr.encoding=UTF-8");
    }

    private static void addDefaultStatusLoggerLevel(java.util.List<String> arguments) {
        for (String argument : arguments) {
            if (argument.startsWith("-Dlog4j2.StatusLogger.level=")) return;
        }
        arguments.add("-Dlog4j2.StatusLogger.level=ERROR");
    }

    static String defaultMaxHeapArgument() {
        long physical = physicalMemoryBytes();
        if (physical < 3 * LUNARARC_GIB) return null;

        long target = (long) (physical * 0.6d);
        long ceiling = physical - LUNARARC_GIB;
        if (target > ceiling) target = ceiling;
        if (target > 8 * LUNARARC_GIB) target = 8 * LUNARARC_GIB;
        if (target < 2 * LUNARARC_GIB) return null;

        long megabytes = (target / (1024L * 1024L) / 256L) * 256L;
        return "-Xmx" + megabytes + "M";
    }

    static long physicalMemoryBytes() {
        try {
            Object bean = java.lang.management.ManagementFactory.getOperatingSystemMXBean();
            Class<?> extended = Class.forName("com.sun.management.OperatingSystemMXBean");
            if (extended.isInstance(bean)) {
                for (String name : new String[] {"getTotalMemorySize", "getTotalPhysicalMemorySize"}) {
                    try {
                        Object value = extended.getMethod(name).invoke(bean);
                        if (value instanceof Number number && number.longValue() > 0L) {
                            return number.longValue();
                        }
                    } catch (ReflectiveOperationException | RuntimeException unavailable) {
                    }
                }
            }
        } catch (Throwable unavailable) {
        }

        long own = Runtime.getRuntime().maxMemory();
        return own == Long.MAX_VALUE ? 0L : own * 4L;
    }

    static Path findArgsFile(Path librariesDir, String loaderPath) throws IOException {
        return findArgsFile(librariesDir, loaderPath, true);
    }

    static Path findArgsFile(Path librariesDir, String loaderPath, boolean fallBackToWholeTree)
            throws IOException {
        if (!Files.isDirectory(librariesDir)) return null;
        String preferred = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")
                ? "win_args.txt" : "unix_args.txt";

        Path scoped = librariesDir.resolve(loaderPath);
        if (Files.isDirectory(scoped)) {
            Path found = firstMatch(scoped, preferred);
            if (found == null) found = firstMatch(scoped, null);
            if (found != null) return found;
        }
        if (!fallBackToWholeTree) return null;
        Path found = firstMatch(librariesDir, preferred);
        return found != null ? found : firstMatch(librariesDir, null);
    }

    /**
     * Every token an args file contributes to a launch command, comments and blank lines dropped.
     */
    static java.util.List<String> readArgsFileTokens(Path argsFile) throws IOException {
        java.util.List<String> tokens = new java.util.ArrayList<>();
        for (String line : Files.readAllLines(argsFile)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            for (String part : trimmed.split(" ")) {
                if (!part.isEmpty()) tokens.add(part);
            }
        }
        return tokens;
    }

    private static Path firstMatch(Path root, String exactName) throws IOException {
        try (java.util.stream.Stream<Path> stream = Files.walk(root)) {
            return stream
                    .filter(path -> exactName == null
                            ? path.getFileName().toString().endsWith("_args.txt")
                            : path.getFileName().toString().equals(exactName))
                    .findFirst()
                    .orElse(null);
        }
    }

    static String missingLaunchJar(java.util.List<String> command) {
        for (int i = 0; i < command.size() - 1; i++) {
            if (!"-jar".equals(command.get(i))) continue;
            String jar = command.get(i + 1);
            if (!Files.isRegularFile(Path.of(jar))) return jar;
        }
        return null;
    }

    static String missingManifestClassPathJar(Path launchJar) {
        if (!Files.isRegularFile(launchJar)) return launchJar.toString();
        java.util.jar.Manifest manifest;
        try (java.util.jar.JarFile jarFile = new java.util.jar.JarFile(launchJar.toFile())) {
            manifest = jarFile.getManifest();
        } catch (IOException unreadable) {
            return launchJar.toString();
        }
        String classPath = manifest == null ? null
                : manifest.getMainAttributes().getValue(java.util.jar.Attributes.Name.CLASS_PATH);
        if (classPath == null || classPath.isBlank()) return null;
        Path base = launchJar.toAbsolutePath().getParent();
        for (String entry : classPath.trim().split("\\s+")) {
            if (entry.isEmpty()) continue;
            if (!Files.isRegularFile(base.resolve(entry))) return entry;
        }
        return null;
    }

    static Path minecraftServerJar(Path workingDir, String mcVersion) {
        Path standard = workingDir.resolve("server.jar");
        if (!Files.exists(standard) || isMinecraftServerJar(standard)) return standard;
        return workingDir.resolve("minecraft_server." + mcVersion + ".jar");
    }

    static boolean isStandardServerJar(Path minecraftServerJar) {
        return minecraftServerJar.getFileName().toString().equals("server.jar");
    }

    static boolean isMinecraftServerJar(Path jar) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            return zip.getEntry("META-INF/versions.list") != null
                    || zip.getEntry("net/minecraft/bundler/Main.class") != null
                    || zip.getEntry("net/minecraft/server/Main.class") != null
                    || zip.getEntry("net/minecraft/server/MinecraftServer.class") != null;
        } catch (IOException unreadable) {
            return false;
        }
    }

    static void pinGameJar(String property, Path minecraftServerJar) {
        if (isStandardServerJar(minecraftServerJar) || System.getProperty(property) != null) return;
        System.out.println("[LunarArc] server.jar is not a Minecraft server jar, so the game is kept as "
                + minecraftServerJar.getFileName() + " and server.jar is left untouched.");
        System.setProperty(property, minecraftServerJar.toAbsolutePath().toString());
    }

    static Path createInstallDirectory(Path workingDir) throws IOException {
        Path root = workingDir.resolve(".lunararc");
        Files.createDirectories(root);
        return Files.createTempDirectory(root, "install-");
    }

    static void adoptServerJar(Path installDir, Path minecraftServerJar) throws IOException {
        Path produced = installDir.resolve("server.jar");
        if (isStandardServerJar(minecraftServerJar) || !Files.exists(produced)) return;
        Files.move(produced, minecraftServerJar, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    static void mergeUp(Path source, Path target) throws IOException {
        try (java.util.stream.Stream<Path> files = Files.walk(source)) {
            for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                Path dest = target.resolve(source.relativize(file));
                Files.createDirectories(dest.getParent());
                Files.move(file, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
        deleteTree(source);
    }

    static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) return;
        try (java.util.stream.Stream<Path> paths = Files.walk(root)) {
            for (Path path : (Iterable<Path>) paths.sorted(java.util.Comparator.reverseOrder())::iterator) {
                Files.deleteIfExists(path);
            }
        }
    }
}
