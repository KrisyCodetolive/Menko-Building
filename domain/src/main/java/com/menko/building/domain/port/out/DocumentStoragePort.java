package com.menko.building.domain.port.out;

import com.menko.building.domain.exception.StorageException;

import java.io.InputStream;

/**
 * Port de stockage de fichiers — S3-ready.
 * L'implémentation locale stocke sur D:/menko-building/uploads/{projectId}/{storedName}.
 * Une future implémentation S3 remplacera ce port sans toucher au domaine.
 */
public interface DocumentStoragePort {

    /**
     * Stocke le fichier et retourne le chemin relatif de stockage.
     *
     * @throws StorageException en cas d'erreur d'écriture
     */
    String store(Long projectId, String storedName, InputStream content, String mimeType);

    /**
     * Retourne un InputStream vers le fichier stocké.
     *
     * @throws StorageException si le fichier n'existe pas ou est illisible
     */
    InputStream retrieve(String storagePath);

    /**
     * Supprime le fichier du stockage. Silencieux si le fichier n'existe pas.
     */
    void delete(String storagePath);
}
