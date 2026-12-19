package ru.daysonee.downloader.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import ru.daysonee.downloader.model.DownloadTask;
import ru.daysonee.downloader.model.DownloadStatus;
import ru.daysonee.downloader.exception.HttpDownloadException;

/**
 * Выполняет попытку скачивания файла по HTTP или HTTPS
 */
public class FileDownloader implements AutoCloseable {
    private static final int BUFFER_SIZE = 8192;

    private final HttpClient client;

    /**
     * Создает загрузчик файлов
     */
    public FileDownloader() {
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    /**
     * Скачивает файл и обновляет прогресс задачи
     *
     * @param task   задача загрузки
     * @param target путь к сохраняемому файлу
     * @return путь к скачаннеому файлу
     * @throws IOException          если произошла ошибка скачивания
     * @throws InterruptedException если запрос прерван
     */
    public Path download(DownloadTask task, Path target) throws IOException, InterruptedException {
        target = target.toAbsolutePath();

        Files.createDirectories(target.getParent());

        Path tempFile = Files.createTempFile(target.getParent(), "download-", ".part");

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(task.getUri())
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());

            try (InputStream input = response.body()) {
                if (response.statusCode() != 200) {
                    throw new HttpDownloadException(response.statusCode());
                }
                long totalBytes = response.headers().firstValueAsLong("Content-Length").orElse(-1);
                synchronized (task) {
                    checkCancelled(task);
                    task.setTotalBytes(totalBytes);
                }
                try (OutputStream output = Files.newOutputStream(tempFile)) {
                    copyBody(input, output, task);
                }

                if (totalBytes != -1 && task.getDownloadedBytes() != totalBytes) {
                    throw new IOException("Размер скачанного файла не совпадает с ожидаемым");
                }
            }
            synchronized (task) {
                checkCancelled(task);

                Path result = Files.move(tempFile, target);
                task.complete();

                return result;
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private void copyBody(InputStream input, OutputStream output,
            DownloadTask task)
            throws IOException, InterruptedException {

        byte[] buffer = new byte[BUFFER_SIZE];
        long downloadedBytes = 0;
        int bytesRead;

        while (true) {
            checkCancelled(task);

            bytesRead = input.read(buffer);

            if (bytesRead == -1) {
                break;
            }

            checkCancelled(task);

            output.write(buffer, 0, bytesRead);
            downloadedBytes += bytesRead;

            synchronized (task) {
                checkCancelled(task);
                task.updateProgress(downloadedBytes);
            }
        }
    }

    /**
     * Проверяет, была ли отменена загрузка
     *
     * @param task задача загрузки
     * @throws InterruptedException если загрузка отменена
     */
    private void checkCancelled(DownloadTask task) throws InterruptedException {

        if (Thread.currentThread().isInterrupted() || task.getStatus() == DownloadStatus.CANCELLED) {
            throw new InterruptedException("Загрузка отменена");
        }
    }

    /**
     * Закрывает HTTP клиент
     */
    @Override
    public void close() {
        client.close();
    }
}
