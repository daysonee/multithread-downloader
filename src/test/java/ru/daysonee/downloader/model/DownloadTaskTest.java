package ru.daysonee.downloader.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;

public class DownloadTaskTest {
    @Test
    void shouldInitializeTaskCorrectly() {
        URI uri = URI.create("https://example.com/archive.zip");
        DownloadTask task = new DownloadTask(1, uri);

        assertEquals(1, task.getId());
        assertEquals(uri, task.getUri());
        assertEquals("archive.zip", task.getFileName());
        assertEquals(DownloadStatus.QUEUED, task.getStatus());
        assertEquals(0L, task.getDownloadedBytes());
        assertEquals(-1L, task.getTotalBytes());
        assertEquals(0, task.getAttempts());
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -1, -100 })
    void shouldRejectInvalidId(int id) {
        assertThrows(IllegalArgumentException.class,
                () -> new DownloadTask(
                        id,
                        URI.create("https://example.com/file.zip")));
    }

    @ParameterizedTest
    @CsvSource({
            "https://example.com/archive.zip, archive.zip",
            "https://example.com/files/image.png, image.png",
            "https://example.com/file.pdf?v=2, file.pdf",
            "https://example.com/download, download",
            "https://example.com/files/, file",
            "https://example.com/, file",
            "https://example.com, file",
            "http://example.com/data.csv, data.csv"
    })
    void shouldExtractFileName(String url, String expectedFileName) {
        DownloadTask task = new DownloadTask(1, URI.create(url));

        assertEquals(expectedFileName, task.getFileName());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ftp://example.com/file.zip",
            "file:///tmp/file.zip",
            "https:/file.zip",
            "archive.zip"
    })
    void shouldRejectInvalidUri(String url) {
        URI uri = URI.create(url);

        assertThrows(IllegalArgumentException.class,
                () -> new DownloadTask(1, uri));
    }

}
