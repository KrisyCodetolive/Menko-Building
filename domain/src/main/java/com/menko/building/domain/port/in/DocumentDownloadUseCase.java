package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Document;

import java.io.InputStream;
import java.time.Instant;

public interface DocumentDownloadUseCase {

    record DownloadTokenResult(String token, Instant expiresAt) {}

    record DownloadResult(Document document, InputStream content) {}

    /**
     * Génère un token temporaire (TTL 30 min) pour téléchargement sécurisé.
     * Stocke le hash SHA-256 du token en base. Retourne le token brut au client.
     */
    DownloadTokenResult generateDownloadToken(Long documentId, Long requestingUserId);

    /**
     * Valide le token, le marque comme utilisé, retourne métadonnées + contenu.
     */
    DownloadResult download(String token);
}
