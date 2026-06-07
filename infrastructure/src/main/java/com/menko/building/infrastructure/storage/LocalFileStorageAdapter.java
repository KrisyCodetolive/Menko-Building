package com.menko.building.infrastructure.storage;

import com.menko.building.domain.exception.StorageException;
import com.menko.building.domain.exception.UnsupportedFileTypeException;
import com.menko.building.domain.port.out.DocumentStoragePort;
import com.menko.building.infrastructure.config.StorageConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.*;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class LocalFileStorageAdapter implements DocumentStoragePort {

    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp",
            "image/vnd.dwg",
            "image/x-dwg",
            "application/acad",
            "application/x-autocad"
    );

    // Taille du buffer pour la détection MIME (magic bytes — quelques KB suffisent)
    private static final int DETECTION_BUFFER_SIZE = 8192;

    private final StorageConfig storageConfig;
    private final Tika tika = new Tika();

    @Override
    public String store(Long projectId, String storedName, InputStream content, String mimeType) {
        try {
            byte[] header = content.readNBytes(DETECTION_BUFFER_SIZE);
            String detectedMime = tika.detect(header);

            if (!ALLOWED_MIME_TYPES.contains(detectedMime)) {
                throw new UnsupportedFileTypeException(detectedMime);
            }

            Path projectDir = resolveProjectDir(projectId);
            Files.createDirectories(projectDir);

            Path destination = safeResolve(projectDir, storedName);

            InputStream fullContent = header.length < DETECTION_BUFFER_SIZE
                    ? new ByteArrayInputStream(header)
                    : new SequenceInputStream(new ByteArrayInputStream(header), content);

            Files.copy(fullContent, destination, StandardCopyOption.REPLACE_EXISTING);

            String storagePath = projectId + "/" + storedName;
            log.info("Document stocké : path={}", storagePath);
            return storagePath;

        } catch (UnsupportedFileTypeException e) {
            throw e;
        } catch (IOException e) {
            throw new StorageException("Échec du stockage du fichier : " + storedName, e);
        }
    }

    @Override
    public InputStream retrieve(String storagePath) {
        Path filePath = safeResolve(baseDir(), storagePath);
        try {
            if (!Files.exists(filePath)) {
                throw new StorageException("Fichier introuvable : " + storagePath);
            }
            return Files.newInputStream(filePath);
        } catch (StorageException e) {
            throw e;
        } catch (IOException e) {
            throw new StorageException("Impossible de lire le fichier : " + storagePath, e);
        }
    }

    @Override
    public void delete(String storagePath) {
        Path filePath = safeResolve(baseDir(), storagePath);
        try {
            Files.deleteIfExists(filePath);
            log.debug("Document supprimé : path={}", storagePath);
        } catch (IOException e) {
            log.warn("Impossible de supprimer le fichier : path={}, error={}", storagePath, e.getMessage());
        }
    }

    // --- helpers ---

    private Path baseDir() {
        return Path.of(storageConfig.getUploadsDir()).toAbsolutePath().normalize();
    }

    private Path resolveProjectDir(Long projectId) {
        return baseDir().resolve(projectId.toString());
    }

    /**
     * Résolution sécurisée — empêche toute traversée de répertoire (../).
     */
    private Path safeResolve(Path base, String relativePath) {
        Path resolved = base.resolve(relativePath).normalize();
        if (!resolved.startsWith(base)) {
            throw new StorageException("Chemin de fichier non autorisé : " + relativePath);
        }
        return resolved;
    }
}
