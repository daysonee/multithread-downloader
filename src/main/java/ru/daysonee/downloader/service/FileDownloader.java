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

/**
 * Выполняет попытку скачивания файла по HTTP или HTTPS
 */
public class FileDownloader {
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
            HttpRequest request = HttpRequest.newBuilder().uri(task.getUri()).GET().build();

            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());

            try (InputStream input = response.body()) {
                if (response.statusCode() != 200) {
                    throw new IOException("Ошибка HTTP: " + response.statusCode());
                }
                long totalBytes = response.headers().firstValueAsLong("Content-Length").orElse(-1);
                task.setTotalBytes(totalBytes);
                try (OutputStream output = Files.newOutputStream(tempFile)) {
                    copyBody(input, output, task);
                }

                if (totalBytes != -1 && task.getDownloadedBytes() != totalBytes) {
                    throw new IOException("Размер скачанного файла не совпадает с ожидаемым");
                }
            }
            return Files.move(tempFile, target);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private void copyBody(InputStream input, OutputStream output, DownloadTask task) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long downloadedBytes = 0;
        int bytesRead;
        while ((bytesRead = input.read(buffer)) != -1) {
            output.write(buffer, 0, bytesRead);
            downloadedBytes += bytesRead;
            task.updateProgress(downloadedBytes);

        }

    }
}
