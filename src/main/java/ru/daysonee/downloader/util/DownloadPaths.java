package ru.daysonee.downloader.util;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

import ru.daysonee.downloader.model.DownloadTask;

/**
 * Класс для формирования безопасных путей к скачиваемым файлам
 */
public class DownloadPaths {

    /**
     * Удаляет недопустимые символы из имени файла
     *
     * @param name исходное имя файла
     * @return безопасное имя файла
     */
    private static String sanitize(String name) {

        name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");

        name = name.strip();
        name = name.replaceAll("[. ]+$", "");

        if (name.isEmpty() || name.getBytes(StandardCharsets.UTF_8).length > 180) {
            return "file";
        }
        return name;
    }

    /**
     * Формирует путь к файлу с учётом существующих файлов
     *
     * @param directory директория сохранения
     * @param task      задача загрузки
     * @return путь к сохраняемому файлу
     */
    public static Path createTarget(Path directory, DownloadTask task) {

        String name = sanitize(task.getFileName());
        String prefix = task.getId() + "-";
        Path target = directory.resolve(prefix + name);
        int counter = 1;
        
        while (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            target = directory.resolve(
                    prefix + counter + "-" + name);
            counter++;
        }

        return target;
    }
}
