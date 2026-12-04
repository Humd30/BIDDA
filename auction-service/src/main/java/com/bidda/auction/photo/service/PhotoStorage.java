package com.bidda.auction.photo.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.bidda.auction.common.ApiException;

@Component
public class PhotoStorage {

    private final Path root;

    public PhotoStorage(@Value("${bidda.storage.photos-dir}") String photosDir) {
        this.root = Paths.get(photosDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create photo directory " + root, e);
        }
    }

    public String store(byte[] bytes, String extension) {
        String fileName = UUID.randomUUID() + "." + extension;
        try {
            Files.write(resolve(fileName), bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot store photo", e);
        }
        return fileName;
    }

    public Path resolve(String fileName) {
        Path path = root.resolve(fileName).normalize();
        if (!path.startsWith(root)) {
            throw ApiException.notFound("Photo not found");
        }
        return path;
    }

    public void delete(String fileName) {
        try {
            Files.deleteIfExists(resolve(fileName));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot delete photo", e);
        }
    }
}
