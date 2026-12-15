package ru.daysonee.downloader.util;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import ru.daysonee.downloader.model.DownloadTask;

/**
 * Rласс для чтения списка адресов cкачиваемых файлов из текстового файла.
 */
public class UrlFileReader {

    /**
     * Читает список URL и создает задачи загрузки
     *
     * @param path путь к текстовому файлу
     * @return список задач загрузки
     * @throws IOException              если не удалось прочитать файл
     * @throws IllegalArgumentException если файл пуст
     *                                  или содержит некорректный адрес
     */
    public static List<DownloadTask> read(Path path)
            throws IOException {

        List<String> lines = Files.readAllLines(path);
        List<DownloadTask> tasks = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();

            if (line.isEmpty()) {
                continue;
            }
            try {
                URI uri = new URI(line);

                DownloadTask task = new DownloadTask(
                        tasks.size() + 1, uri);

                tasks.add(task);

            } catch (URISyntaxException | IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "Некорректный URL в строке " + (i + 1) + ": " + line, e);
            }
        }
        if (tasks.isEmpty()) {
            throw new IllegalArgumentException("Файл не содержит ссылок");
        }
        return tasks;
    }
}