package com.pixulse.raytracing.vulkan;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class NativeLibrary {
    private NativeLibrary() {}

    static Path verify(Path path) throws IOException {
        if (!path.isAbsolute() || !Files.isRegularFile(path)) throw new IOException("Missing absolute FishRTX.dll path");
        try (var resource = NativeLibrary.class.getResourceAsStream("FishRTX.sha256")) {
            if (resource == null) throw new IOException("Missing FishRTX.dll checksum");
            String expected = new String(resource.readAllBytes(), StandardCharsets.US_ASCII).strip();
            var digest = MessageDigest.getInstance("SHA-256");
            try (var input = new DigestInputStream(Files.newInputStream(path), digest)) {
                input.transferTo(OutputStream.nullOutputStream());
            }
            if (!HexFormat.of().formatHex(digest.digest()).equals(expected))
                throw new IOException("FishRTX.dll does not match this mod release");
            return path;
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }
}
