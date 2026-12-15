package ru.daysonee.downloader.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.daysonee.downloader.model.DownloadTask;

import static org.junit.jupiter.api.Assertions.*;

public class UrlFileReaderTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldReadUrls() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file, """
                https://example.com/file.zip

                  https://example.com/image.png
                """);

        List<DownloadTask> tasks = UrlFileReader.read(file);

        assertEquals(2, tasks.size());
        assertEquals(1, tasks.get(0).getId());
        assertEquals(2, tasks.get(1).getId());
        assertEquals("file.zip", tasks.get(0).getFileName());
        assertEquals("image.png", tasks.get(1).getFileName());
    }

    @Test
    void shouldRejectInvalidUrl() throws IOException {
        Path file = tempDir.resolve("urls.txt");
        Files.writeString(file, "ftp://example.com/file.zip");

        assertThrows(IllegalArgumentException.class,
                () -> UrlFileReader.read(file));
    }

    @Test
    void shouldRejectEmptyFile() throws IOException {
        Path file = tempDir.resolve("urls.txt");
        Files.writeString(file, "");

        assertThrows(IllegalArgumentException.class,
                () -> UrlFileReader.read(file));
    }
}