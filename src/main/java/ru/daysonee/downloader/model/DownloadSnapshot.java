package ru.daysonee.downloader.model;

import java.net.URI;
import java.time.Instant;
import java.time.Duration;

/**
 * Неизменяемый снимок состояния задачи загрузки
 *
 * @param id идентификатор загрузки
 * @param uri адрес скачиваемого файла
 * @param fileName имя файла
 * @param status состояние загрузки
 * @param downloadedBytes количество скачанных байтов
 * @param totalBytes общий размер файла
 * @param attempts количество попыток загрузки
 * @param startTime время начала загрузки
 * @param endTime время завершения загрузки
 * @param errorMessage сообщение об ошибке
 * @param progress процент завершения загрузки
 * @param duration продолжительность загрузки
 */
public record DownloadSnapshot(
        int id,
        URI uri,
        String fileName,
        DownloadStatus status,
        long downloadedBytes,
        long totalBytes,
        int attempts,
        Instant startTime,
        Instant endTime,
        String errorMessage,
        double progress,
        Duration duration
) {
}