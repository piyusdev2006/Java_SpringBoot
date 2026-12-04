package com.researchnet.researchnetwork.util;

/**
 * Documents the native libtorrent4j libraries supported on each platform.
 * <p>
 * The actual {@code java.library.path} is configured via Maven OS profiles
 * in {@code pom.xml}. During the build, the maven-dependency-plugin unpacks
 * the native library for every supported platform into
 * {@code target/native-extracted/}, and the active OS profile selects the
 * correct subdirectory for {@code java.library.path}.
 * <p>
 * Supported platforms:
 * <ul>
 *   <li>Windows x86_64 &rarr; {@code lib/x86_64/libtorrent4j.dll}</li>
 *   <li>Linux x86_64 &rarr; {@code lib/x86_64/libtorrent4j.so}</li>
 *   <li>Linux aarch64 &rarr; {@code lib/arm/libtorrent4j.so}</li>
 *   <li>macOS aarch64 &rarr; {@code lib/arm64/libtorrent4j.dylib}</li>
 * </ul>
 */
public final class NativeLibrarySupport {

    private NativeLibrarySupport() {
    }

    /**
     * A supported native platform with its library file name and
     * extracted directory path relative to {@code target/native-extracted/}.
     */
    public enum Platform {
        WINDOWS_X86_64("windows", "x86_64", "libtorrent4j.dll", "lib/x86_64"),
        LINUX_X86_64("linux", "x86_64", "libtorrent4j.so", "lib/x86_64"),
        LINUX_AARCH64("linux", "aarch64", "libtorrent4j.so", "lib/arm"),
        MACOS_AARCH64("mac", "aarch64", "libtorrent4j.dylib", "lib/arm64");

        private final String osFamily;
        private final String osArch;
        private final String libraryName;
        private final String extractedPath;

        Platform(String osFamily, String osArch, String libraryName, String extractedPath) {
            this.osFamily = osFamily;
            this.osArch = osArch;
            this.libraryName = libraryName;
            this.extractedPath = extractedPath;
        }

        public String getOsFamily() {
            return osFamily;
        }

        public String getOsArch() {
            return osArch;
        }

        public String getLibraryName() {
            return libraryName;
        }

        public String getExtractedPath() {
            return extractedPath;
        }
    }

    /**
     * Detects the platform of the current JVM based on {@code os.name} and
     * {@code os.arch} system properties.
     *
     * @throws UnsupportedOperationException if the current platform is not supported
     */
    public static Platform detectCurrentPlatform() {
        String os = System.getProperty("os.name", "").toLowerCase();
        String arch = System.getProperty("os.arch", "").toLowerCase();

        if (os.contains("win")) {
            return Platform.WINDOWS_X86_64;
        }
        if (os.contains("linux")) {
            if ("aarch64".equals(arch)) {
                return Platform.LINUX_AARCH64;
            }
            return Platform.LINUX_X86_64;
        }
        if (os.contains("mac") || os.contains("darwin")) {
            return Platform.MACOS_AARCH64;
        }
        throw new UnsupportedOperationException(
                "Unsupported platform: os.name=" + os + ", os.arch=" + arch);
    }
}