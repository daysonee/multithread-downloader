package ru.daysonee.downloader.service;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.daysonee.downloader.model.DownloadTask;

import static org.junit.jupiter.api.Assertions.*;

public class FileDownloaderTest {

    @TempDir
    Path tempDir;

    private HttpServer server;
    private FileDownloader downloader;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        server.start();
        downloader = new FileDownloader();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }

        if (downloader != null) {
            downloader.close();
        }
    }

    private URI createUri(String path) {
        return URI.create("http://127.0.0.1:"
                + server.getAddress().getPort() + path);
    }

    @Test
    void shouldDownloadFile() throws Exception {
        byte[] content = new byte[20000];
        new Random(42).nextBytes(content);

        server.createContext("/file", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(200, content.length);
                exchange.getResponseBody().write(content);
            }
        });

        DownloadTask task = new DownloadTask(1, createUri("/file"));
        Path target = tempDir.resolve("file.bin");

        task.startDownload();

        downloader.download(task, target);

        assertTrue(Files.exists(target));
        assertArrayEquals(content, Files.readAllBytes(target));
        assertEquals(20000L, task.getTotalBytes());
        assertEquals(20000L, task.getDownloadedBytes());
        assertEquals(100.0, task.getProgress());
    }

    @Test
    void shouldHandleHttpError() throws IOException {
        server.createContext("/missing", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(404, -1);
            }
        });

        DownloadTask task = new DownloadTask(1, createUri("/missing"));
        Path target = tempDir.resolve("file.bin");

        task.startDownload();

        IOException exception = assertThrows(IOException.class,
                () -> downloader.download(task, target));

        assertTrue(exception.getMessage().contains("404"));
        assertFalse(Files.exists(target));

        try (var files = Files.list(tempDir)) {
            assertEquals(0L, files.count());
        }
    }
}