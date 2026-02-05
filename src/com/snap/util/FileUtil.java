package com.snap.util;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

public class FileUtil {
    public static byte[] readFile(Path path) throws IOException {
        return Files.readAllBytes(path);
    }

    public static String readFileAsString(Path path) throws IOException {
        return new String(Files.readAllBytes(path));
    }

    public static void writeFile(Path path, byte[] data) throws IOException {
        Files.createDirectories(path.getParent());

        Files.write(path, data);
    }

    public static void writeFile(Path path, String content) throws IOException {
        writeFile(path, content.getBytes());
    }

    public static byte[] compress(byte[] data) throws IOException {
        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();

        try (DeflaterOutputStream compressor = new DeflaterOutputStream(outputBuffer)) {
            compressor.write(data);
        }

        return outputBuffer.toByteArray();
    }

    public static byte[] decompress(byte[] compressedData) throws IOException {
        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();

        ByteArrayInputStream inputBuffer = new ByteArrayInputStream(compressedData);

        try (InflaterInputStream decompressor = new InflaterInputStream(inputBuffer)) {
            byte[] buffer = new byte[1024];
            int bytesRead;

            while((bytesRead = decompressor.read(buffer)) > 0) {
                outputBuffer.write(buffer, 0, bytesRead);
            }
        }

        return outputBuffer.toByteArray();
    }

    public static boolean exists(Path path) {
        return Files.exists(path);
    }

    public static boolean isDirectory(Path path) {
        return Files.isDirectory(path);
    }

    public static void createDirectories(Path path) throws IOException {
        Files.createDirectories(path);
    }
}
