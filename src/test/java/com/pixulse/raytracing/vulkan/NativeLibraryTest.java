package com.pixulse.raytracing.vulkan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class NativeLibraryTest {
    @Test void acceptsPackagedDllWithoutLoadingIt() throws IOException {
        var dll = Path.of(System.getProperty("test.rtx.dll"));
        assertEquals(dll, NativeLibrary.verify(dll));
    }

    @Test void rejectsMissingRelativeAndMismatchedBinaries(@TempDir Path dir) throws IOException {
        var dll = dir.resolve("FishRTX.dll");
        assertThrows(IOException.class, () -> NativeLibrary.verify(dll));
        assertThrows(IOException.class, () -> NativeLibrary.verify(dll.getFileName()));
        Files.writeString(dll, "invalid");
        assertThrows(IOException.class, () -> NativeLibrary.verify(dll));
    }
}
