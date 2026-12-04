package com.researchnet.researchnetwork.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeLibrarySupportTest {

    @Test
    void windowsUsesDllLibrary() {
        assertEquals("libtorrent4j.dll",
                NativeLibrarySupport.Platform.WINDOWS_X86_64.getLibraryName());
        assertEquals("lib/x86_64",
                NativeLibrarySupport.Platform.WINDOWS_X86_64.getExtractedPath());
        assertEquals("windows",
                NativeLibrarySupport.Platform.WINDOWS_X86_64.getOsFamily());
        assertEquals("x86_64",
                NativeLibrarySupport.Platform.WINDOWS_X86_64.getOsArch());
    }

    @Test
    void linuxX86_64UsesSoLibrary() {
        assertEquals("libtorrent4j.so",
                NativeLibrarySupport.Platform.LINUX_X86_64.getLibraryName());
        assertEquals("lib/x86_64",
                NativeLibrarySupport.Platform.LINUX_X86_64.getExtractedPath());
        assertEquals("linux",
                NativeLibrarySupport.Platform.LINUX_X86_64.getOsFamily());
        assertEquals("x86_64",
                NativeLibrarySupport.Platform.LINUX_X86_64.getOsArch());
    }

    @Test
    void linuxAarch64UsesArmDirectory() {
        assertEquals("libtorrent4j.so",
                NativeLibrarySupport.Platform.LINUX_AARCH64.getLibraryName());
        assertEquals("lib/arm",
                NativeLibrarySupport.Platform.LINUX_AARCH64.getExtractedPath());
        assertEquals("linux",
                NativeLibrarySupport.Platform.LINUX_AARCH64.getOsFamily());
        assertEquals("aarch64",
                NativeLibrarySupport.Platform.LINUX_AARCH64.getOsArch());
    }

    @Test
    void macosUsesDylibLibrary() {
        assertEquals("libtorrent4j.dylib",
                NativeLibrarySupport.Platform.MACOS_AARCH64.getLibraryName());
        assertEquals("lib/arm64",
                NativeLibrarySupport.Platform.MACOS_AARCH64.getExtractedPath());
        assertEquals("mac",
                NativeLibrarySupport.Platform.MACOS_AARCH64.getOsFamily());
        assertEquals("aarch64",
                NativeLibrarySupport.Platform.MACOS_AARCH64.getOsArch());
    }

    @Test
    void allPlatformsHaveNonEmptyMetadata() {
        for (NativeLibrarySupport.Platform platform :
                NativeLibrarySupport.Platform.values()) {
            assertNotNull(platform.getOsFamily());
            assertNotNull(platform.getOsArch());
            assertNotNull(platform.getLibraryName());
            assertNotNull(platform.getExtractedPath());
            assertTrue(platform.getLibraryName().length() > 0);
            assertTrue(platform.getExtractedPath().length() > 0);
        }
    }

    @Test
    void linuxX86_64AndAarch64HaveDistinctPaths() {
        assertNotEquals(
                NativeLibrarySupport.Platform.LINUX_X86_64.getExtractedPath(),
                NativeLibrarySupport.Platform.LINUX_AARCH64.getExtractedPath());
    }

    @Test
    void eachPlatformHasDistinctLibraryExtension() {
        assertTrue(
                NativeLibrarySupport.Platform.WINDOWS_X86_64.getLibraryName()
                        .endsWith(".dll"));
        assertTrue(
                NativeLibrarySupport.Platform.LINUX_X86_64.getLibraryName()
                        .endsWith(".so"));
        assertTrue(
                NativeLibrarySupport.Platform.LINUX_AARCH64.getLibraryName()
                        .endsWith(".so"));
        assertTrue(
                NativeLibrarySupport.Platform.MACOS_AARCH64.getLibraryName()
                        .endsWith(".dylib"));
    }
}