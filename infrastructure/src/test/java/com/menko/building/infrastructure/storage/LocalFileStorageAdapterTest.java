package com.menko.building.infrastructure.storage;

import com.menko.building.domain.exception.StorageException;
import com.menko.building.domain.exception.UnsupportedFileTypeException;
import com.menko.building.infrastructure.config.StorageConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageAdapterTest {

    @TempDir
    Path tempDir;

    LocalFileStorageAdapter sut;

    @BeforeEach
    void setUp() {
        StorageConfig config = new StorageConfig();
        config.setUploadsDir(tempDir.toString());
        sut = new LocalFileStorageAdapter(config);
    }

    // ===== store — happy path =====

    @Test
    void store_pdfContent_storesFileAndReturnsPath() throws Exception {
        InputStream pdf = pdfStream();

        String path = sut.store(1L, "plan.pdf", pdf, "application/pdf");

        assertThat(path).isEqualTo("1/plan.pdf");
        assertThat(Files.exists(tempDir.resolve("1/plan.pdf"))).isTrue();
    }

    @Test
    void store_jpegContent_storesFile() throws Exception {
        InputStream jpeg = jpegStream();

        String path = sut.store(2L, "photo.jpg", jpeg, "image/jpeg");

        assertThat(path).isEqualTo("2/photo.jpg");
        assertThat(Files.exists(tempDir.resolve("2/photo.jpg"))).isTrue();
    }

    // ===== store — forbidden MIME =====

    @Test
    void store_executableContent_throwsUnsupportedFileType() {
        // Windows EXE magic bytes (MZ header) → application/x-msdownload — not in allowed list
        byte[] mzHeader = buildBytes(new byte[]{0x4D, 0x5A}, 64);
        assertThatThrownBy(() -> sut.store(1L, "malware.pdf", new ByteArrayInputStream(mzHeader), null))
                .isInstanceOf(UnsupportedFileTypeException.class);
    }

    // ===== store — path traversal =====

    @Test
    void store_pathTraversal_throwsStorageException() {
        InputStream pdf = pdfStream();
        assertThatThrownBy(() -> sut.store(1L, "../../etc/passwd", pdf, null))
                .isInstanceOf(StorageException.class);
    }

    // ===== retrieve =====

    @Test
    void retrieve_existingFile_returnsInputStream() throws Exception {
        sut.store(3L, "doc.pdf", pdfStream(), "application/pdf");

        InputStream result = sut.retrieve("3/doc.pdf");

        assertThat(result).isNotNull();
        assertThat(result.read()).isNotEqualTo(-1);
        result.close();
    }

    @Test
    void retrieve_missingFile_throwsStorageException() {
        assertThatThrownBy(() -> sut.retrieve("99/missing.pdf"))
                .isInstanceOf(StorageException.class);
    }

    @Test
    void retrieve_pathTraversal_throwsStorageException() {
        assertThatThrownBy(() -> sut.retrieve("../../../etc/shadow"))
                .isInstanceOf(StorageException.class);
    }

    // ===== delete =====

    @Test
    void delete_existingFile_deletesFile() throws Exception {
        sut.store(4L, "to-delete.pdf", pdfStream(), "application/pdf");

        sut.delete("4/to-delete.pdf");

        assertThat(Files.exists(tempDir.resolve("4/to-delete.pdf"))).isFalse();
    }

    @Test
    void delete_missingFile_doesNotThrow() {
        // deleteIfExists — silent on missing file
        sut.delete("99/phantom.pdf");
    }

    // ===== helpers =====

    /** Minimal valid PDF magic bytes padded to force full buffer read. */
    private InputStream pdfStream() {
        byte[] content = buildBytes(new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D}, 256); // %PDF-
        return new ByteArrayInputStream(content);
    }

    /** Minimal valid JPEG magic bytes. */
    private InputStream jpegStream() {
        byte[] content = buildBytes(new byte[]{(byte)0xFF, (byte)0xD8, (byte)0xFF}, 256);
        return new ByteArrayInputStream(content);
    }

    private byte[] buildBytes(byte[] magic, int totalSize) {
        byte[] result = new byte[totalSize];
        System.arraycopy(magic, 0, result, 0, Math.min(magic.length, totalSize));
        return result;
    }
}
