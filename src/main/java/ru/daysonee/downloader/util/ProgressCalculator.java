package ru.daysonee.downloader.util;

/**
 * класс для вычисления прогресса загрузки файла
 */
public class ProgressCalculator {

    /**
     * вычисляет процент скачанных данных
     *
     * @param downloadedBytes количество скачанных байтов
     * @param totalBytes общий размер файла в байтах
     * @return процент завершения загрузки от 0 до 100
     * @throws IllegalArgumentException если размер файла
     *         неположительный или количество скачанных байтов
     *         выходит за допустимые границы
     */
    public static double calculate(long downloadedBytes, long totalBytes) {
        if (totalBytes <= 0) {
            throw new IllegalArgumentException(
                    "Размер файла должен быть положительным");
        }

        if (downloadedBytes < 0 || downloadedBytes > totalBytes) {
            throw new IllegalArgumentException(
                    "Некорректное количество скачанных байтов");
        }

        return (double) downloadedBytes / totalBytes * 100;
    }
}