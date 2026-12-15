package ru.daysonee.downloader.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import ru.daysonee.downloader.model.DownloadSnapshot;
import ru.daysonee.downloader.model.DownloadStatus;

/**
 * Формирует и сохраняет текстовые отчеты о загрузках
 */
public class ReportService {

    /**
     * Формирует текстовый отчет на основе снимков загрузок
     *
     * @param snapshots снимки состояний загрузок
     * @return текст сформированного отчёта
     */
    public String generate(List<DownloadSnapshot> snapshots) {
        StringBuilder builder = new StringBuilder();

        long completed = countStatus(snapshots, DownloadStatus.COMPLETED);
        long failed = countStatus(snapshots, DownloadStatus.FAILED);
        long cancelled = countStatus(snapshots, DownloadStatus.CANCELLED);

        builder.append("ОТЧЁТ О ЗАГРУЗКАХ\n\n")
                .append("Время формирования: ")
                .append(Instant.now()).append("\n")
                .append("Всего загрузок: ")
                .append(snapshots.size()).append("\n")
                .append("Успешно завершено: ")
                .append(completed).append("\n")
                .append("Завершено с ошибкой: ")
                .append(failed).append("\n")
                .append("Отменено: ")
                .append(cancelled).append("\n")
                .append("Не завершено: ")
                .append(snapshots.size() - completed - failed - cancelled)
                .append("\n");

        for (DownloadSnapshot snapshot : snapshots) {
            appendDownload(builder, snapshot);
        }

        return builder.toString();
    }

    /**
     * Подсчитывает количество загрузок с указанным статусом
     *
     * @param snapshots снимки загрузок
     * @param status искомый статус
     * @return количество загрузок
     */
    private long countStatus(List<DownloadSnapshot> snapshots,
                             DownloadStatus status) {
        return snapshots.stream()
                .filter(snapshot -> snapshot.status() == status)
                .count();
    }

    /**
     * Добавляет информацию об отдельной загрузке в отчет
     *
     * @param builder формируемый отчет
     * @param snapshot снимок состояния загрузки
     */
    private void appendDownload(StringBuilder builder,
                                DownloadSnapshot snapshot) {

        builder.append("\n================================\n\n")
                .append("ID: ").append(snapshot.id()).append("\n")
                .append("Файл: ").append(snapshot.fileName()).append("\n")
                .append("URL: ").append(snapshot.uri()).append("\n")
                .append("Статус: ")
                .append(snapshot.status().getDescription()).append("\n")
                .append("Скачано байтов: ")
                .append(snapshot.downloadedBytes()).append("\n")
                .append("Размер файла: ")
                .append(snapshot.totalBytes() == -1
                        ? "неизвестен"
                        : Long.toString(snapshot.totalBytes()))
                .append("\n")
                .append("Прогресс: ")
                .append(snapshot.progress() == -1
                        ? "неизвестен"
                        : String.format(Locale.ROOT,
                                "%.2f%%", snapshot.progress()))
                .append("\n")
                .append("Количество попыток: ")
                .append(snapshot.attempts()).append("\n")
                .append("Начало: ")
                .append(snapshot.startTime() == null
                        ? "—" : snapshot.startTime().toString())
                .append("\n")
                .append("Завершение: ")
                .append(snapshot.endTime() == null
                        ? "—" : snapshot.endTime().toString())
                .append("\n")
                .append("Продолжительность: ")
                .append(String.format(Locale.ROOT, "%.2f сек.",
                        snapshot.duration().toMillis() / 1000.0))
                .append("\n")
                .append("Ошибка: ")
                .append(snapshot.errorMessage() == null
                        ? "—" : snapshot.errorMessage())
                .append("\n");
    }

    /**
     * Сохраняет отчет в текстовый файл
     *
     * @param snapshots снимки состояний загрузок
     * @param path путь к файлу отчета
     * @throws IOException если не удалось сохранить отчет
     */
    public void save(List<DownloadSnapshot> snapshots, Path path)
            throws IOException {
        Files.writeString(path, generate(snapshots));
    }
}