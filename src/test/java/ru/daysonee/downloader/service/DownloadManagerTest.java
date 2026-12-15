package ru.daysonee.downloader.service;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import ru.daysonee.downloader.model.DownloadTask;
import ru.daysonee.downloader.model.DownloadStatus;

import static org.junit.jupiter.api.Assertions.*;

public class DownloadManagerTest {

    @TempDir
    Path tempDir;

    private HttpServer server;
    private ExecutorService serverExecutor;

    private static final byte[] CONTENT = new byte[20000];

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        serverExecutor = Executors.newCachedThreadPool();
        server.setExecutor(serverExecutor);
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
        serverExecutor.shutdownNow();
    }

    private DownloadTask createTask(int id) {
        URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/file");

        return new DownloadTask(id, uri);
    }

    private Path target(int id) {
        return tempDir.resolve("file-" + id + ".bin");
    }

    private void respond(HttpExchange exchange, int code)
            throws IOException {

        try (exchange) {
            if (code == 200) {
                exchange.sendResponseHeaders(200, CONTENT.length);
                exchange.getResponseBody().write(CONTENT);
            } else {
                exchange.sendResponseHeaders(code, -1);
            }
        }
    }

    private void registerBlockingFile(
            CountDownLatch started, CountDownLatch release) {

        server.createContext("/file", exchange -> {
            try (exchange) {
                started.countDown();

                try {
                    if (!release.await(10, TimeUnit.SECONDS)) {
                        throw new IOException("Истекло время ожидания");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }

                exchange.sendResponseHeaders(200, CONTENT.length);
                exchange.getResponseBody().write(CONTENT);
            }
        });
    }

    @Test
    void shouldDownloadInParallel() throws Exception {
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);

        registerBlockingFile(started, release);

        try (DownloadManager manager = new DownloadManager(2)) {
            DownloadTask first = createTask(1);
            DownloadTask second = createTask(2);
            DownloadTask third = createTask(3);

            var f1 = manager.submit(first, target(1));
            var f2 = manager.submit(second, target(2));
            var f3 = manager.submit(third, target(3));

            try {
                assertTrue(started.await(5, TimeUnit.SECONDS));

                assertEquals(DownloadStatus.DOWNLOADING,
                        first.getStatus());

                assertEquals(DownloadStatus.DOWNLOADING,
                        second.getStatus());

                assertEquals(DownloadStatus.QUEUED,
                        third.getStatus());

            } finally {
                release.countDown();
            }

            assertEquals(DownloadStatus.COMPLETED,
                    f1.get(10, TimeUnit.SECONDS).status());

            assertEquals(DownloadStatus.COMPLETED,
                    f2.get(10, TimeUnit.SECONDS).status());

            assertEquals(DownloadStatus.COMPLETED,
                    f3.get(10, TimeUnit.SECONDS).status());
        }
    }

    @Test
    void shouldRetryAfterServerError() throws Exception {
        AtomicInteger requests = new AtomicInteger(0);

        server.createContext("/file", exchange -> {
            int attempt = requests.incrementAndGet();
            respond(exchange, attempt == 1 ? 503 : 200);
        });

        try (DownloadManager manager = new DownloadManager(1)) {
            var result = manager.submit(createTask(1), target(1)).get(10, TimeUnit.SECONDS);

            assertEquals(DownloadStatus.COMPLETED, result.status());
            assertEquals(2, result.attempts());
            assertEquals(2, requests.get());
            assertTrue(Files.exists(target(1)));
        }
    }

    @Test
    void shouldNotRetryAfterNotFound() throws Exception {
        server.createContext("/file",
                exchange -> respond(exchange, 404));

        try (DownloadManager manager = new DownloadManager(1)) {
            var result = manager.submit(createTask(1), target(1)).get(10, TimeUnit.SECONDS);

            assertEquals(DownloadStatus.FAILED, result.status());
            assertEquals(1, result.attempts());
            assertFalse(Files.exists(target(1)));
        }
    }

    @Test
    void shouldCancelDownloads() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        registerBlockingFile(started, release);

        try (DownloadManager manager = new DownloadManager(1)) {
            DownloadTask first = createTask(1);
            DownloadTask second = createTask(2);

            var f1 = manager.submit(first, target(1));
            var f2 = manager.submit(second, target(2));

            try {
                assertTrue(started.await(5, TimeUnit.SECONDS));

                assertTrue(manager.cancel(2));
                assertTrue(manager.cancel(1));

                assertEquals(DownloadStatus.CANCELLED,
                        first.getStatus());

                assertEquals(DownloadStatus.CANCELLED,
                        second.getStatus());

                assertTrue(f1.isCancelled());
                assertTrue(f2.isCancelled());
                assertEquals(0, second.getAttempts());

            } finally {
                release.countDown();
            }
        }

        assertFalse(Files.exists(target(1)));
        assertFalse(Files.exists(target(2)));

        try (var files = Files.list(tempDir)) {
            assertEquals(0L, files.count());
        }
    }
}