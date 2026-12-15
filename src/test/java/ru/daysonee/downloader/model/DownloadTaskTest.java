package ru.daysonee.downloader.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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

    private DownloadTask createTask() {
        return new DownloadTask(
                1, URI.create("https://example.com/file.zip"));
    }

    @Test
    void shouldStartDownload() {
        DownloadTask task = createTask();

        task.startDownload();

        assertEquals(DownloadStatus.DOWNLOADING, task.getStatus());
        assertEquals(1, task.getAttempts());
        assertNotNull(task.getStartTime());
        assertNull(task.getEndTime());
    }

    @Test
    void shouldRejectRepeatedStart() {
        DownloadTask task = createTask();
        task.startDownload();

        assertThrows(IllegalStateException.class, task::startDownload);
    }

    @Test
    void shouldUpdateProgress() {
        DownloadTask task = createTask();
        task.startDownload();
        task.setTotalBytes(1000);
        task.updateProgress(500);

        assertEquals(1000L, task.getTotalBytes());
        assertEquals(500L, task.getDownloadedBytes());
        assertEquals(50.0, task.getProgress(), 0.0001);
    }

    @Test
    void shouldHandleUnknownFileSize() {
        DownloadTask task = createTask();
        task.startDownload();
        task.setTotalBytes(-1);
        task.updateProgress(500);

        assertEquals(500L, task.getDownloadedBytes());
        assertEquals(-1.0, task.getProgress());
    }

    @Test
    void shouldHandleEmptyFile() {
        DownloadTask task = createTask();
        task.startDownload();
        task.setTotalBytes(0);

        assertEquals(0.0, task.getProgress());

        task.complete();

        assertEquals(100.0, task.getProgress());
    }

    @Test
    void shouldRejectInvalidProgress() {
        DownloadTask task = createTask();
        task.startDownload();
        task.setTotalBytes(1000);
        task.updateProgress(500);

        assertThrows(IllegalArgumentException.class,
                () -> task.updateProgress(-1));

        assertThrows(IllegalArgumentException.class,
                () -> task.updateProgress(400));

        assertThrows(IllegalArgumentException.class,
                () -> task.updateProgress(1001));
    }

    @Test
    void shouldRejectInvalidFileSize() {
        DownloadTask task = createTask();
        task.startDownload();
        task.updateProgress(500);

        assertThrows(IllegalArgumentException.class,
                () -> task.setTotalBytes(-2));

        assertThrows(IllegalArgumentException.class,
                () -> task.setTotalBytes(400));
    }

    @Test
    void shouldCompleteDownload() {
        DownloadTask task = createTask();
        task.startDownload();
        task.setTotalBytes(1000);
        task.updateProgress(1000);

        task.complete();

        assertEquals(DownloadStatus.COMPLETED, task.getStatus());
        assertEquals(100.0, task.getProgress());
        assertNotNull(task.getEndTime());
        assertNull(task.getErrorMessage());
    }

    @Test
    void shouldRejectIncompleteDownload() {
        DownloadTask task = createTask();
        task.startDownload();
        task.setTotalBytes(1000);
        task.updateProgress(500);

        assertThrows(IllegalStateException.class, task::complete);
        assertEquals(DownloadStatus.DOWNLOADING, task.getStatus());
    }

    @Test
    void shouldCompleteDownloadWithUnknownSize() {
        DownloadTask task = createTask();
        task.startDownload();
        task.updateProgress(500);

        task.complete();

        assertEquals(DownloadStatus.COMPLETED, task.getStatus());
        assertEquals(100.0, task.getProgress());
    }

    @Test
    void shouldRetryDownload() {
        DownloadTask task = createTask();
        task.startDownload();
        task.setTotalBytes(1000);
        task.updateProgress(500);

        Instant firstStartTime = task.getStartTime();

        task.retry("Ошибка соединения");

        assertEquals(DownloadStatus.RETRYING, task.getStatus());
        assertEquals("Ошибка соединения", task.getErrorMessage());
        assertEquals(1, task.getAttempts());
        assertNull(task.getEndTime());

        task.startDownload();

        assertEquals(DownloadStatus.DOWNLOADING, task.getStatus());
        assertEquals(2, task.getAttempts());
        assertEquals(0L, task.getDownloadedBytes());
        assertEquals(-1L, task.getTotalBytes());
        assertEquals(firstStartTime, task.getStartTime());
        assertNull(task.getErrorMessage());
    }

    @Test
    void shouldReturnZeroDurationBeforeStart() {
        DownloadTask task = createTask();

        assertEquals(Duration.ZERO, task.getDuration());
    }

    @Test
    void shouldReturnCompletedDownloadDuration() {
        DownloadTask task = createTask();
        task.startDownload();
        task.complete();

        Duration expected = Duration.between(
                task.getStartTime(), task.getEndTime());

        assertEquals(expected, task.getDuration());
    }
}
