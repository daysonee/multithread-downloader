package ru.daysonee.downloader.model;

import java.net.URI;
import java.time.Instant;
import java.time.Duration;
import ru.daysonee.downloader.util.ProgressCalculator;

/**
 * Представление задачи скачивания файла по HTTP или HTTPS.
 */
public class DownloadTask {

    private final int id;
    private final URI uri;
    private String fileName;
    private DownloadStatus status;
    private long downloadedBytes;
    private long totalBytes;
    private int attempts;

    private Instant startTime;
    private Instant endTime;
    private String errorMessage;

    /**
     * Создаёт новую задачу загрузки со статусом
     * {@link DownloadStatus#QUEUED}
     *
     * @param id  уникальный id загрузки
     * @param uri адрес скачиваемого файла
     * @throws IllegalArgumentException если идентификатор неположительный или URI
     *                                  некорректен
     */
    public DownloadTask(int id, URI uri) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID загрузки должен быть положительным");
        }

        if (uri == null) {
            throw new IllegalArgumentException("URI равен null");
        }

        if (uri.getHost() == null) {
            throw new IllegalArgumentException("В URI отсутствует имя сервера");
        }
        if (uri.getPort() > 65535 || uri.getPort() == 0) {
            throw new IllegalArgumentException("Некорректный номер порта");
        }
        if (!("http".equalsIgnoreCase(uri.getScheme())
                || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("Поддерживаются только протоколы HTTP и HTTPS");
        }

        this.id = id;
        this.uri = uri;
        this.fileName = extractFileName(uri);
        this.status = DownloadStatus.QUEUED;
        this.downloadedBytes = 0;
        this.totalBytes = -1;
        this.attempts = 0;
        this.startTime = null;
        this.endTime = null;
        this.errorMessage = null;
    }

    /**
     * Извлекает предварительное имя файла из пути URI.
     * Если имени нет, возвращает "file"
     *
     * @param uri адрес скачиваемого файла
     * @return предварительное имя файла
     */
    private static String extractFileName(URI uri) {
        String path = uri.getPath();

        if (path.isEmpty() || path.endsWith("/")) {
            return "file";
        }

        return path.substring(path.lastIndexOf('/') + 1);
    }

    /**
     * Возвращает идентификатор загрузки
     *
     * @return идентификатор загрузки
     */
    public int getId() {
        return id;
    }

    /**
     * Возвращает адрес скачиваемого файла
     *
     * @return URI файла
     */
    public URI getUri() {
        return uri;
    }

    /**
     * Возвращает имя скачиваемого файла
     *
     * @return имя файла
     */
    public synchronized String getFileName() {
        return fileName;
    }

    /**
     * Возвращает текущее состояние загрузки
     *
     * @return состояние загрузки
     */
    public synchronized DownloadStatus getStatus() {
        return status;
    }

    /**
     * Возвращает количество скачанных данных
     *
     * @return количество скачанных байтов
     */
    public synchronized long getDownloadedBytes() {
        return downloadedBytes;
    }

    /**
     * Возвращает общий размер скачиваемого файла
     *
     * @return размер файла в байтах или -1, если размер неизвестен
     */
    public synchronized long getTotalBytes() {
        return totalBytes;
    }

    /**
     * Возвращает количество начатых попыток загрузки
     *
     * @return количество попыток
     */
    public synchronized int getAttempts() {
        return attempts;
    }

    /**
     * Возвращает время начала первой попытки загрузки
     *
     * @return время начала или null, если загрузка не начиналась
     */
    public synchronized Instant getStartTime() {
        return startTime;
    }

    /**
     * Возвращает время завершения загрузки
     *
     * @return время завершения или null, если загрузка не завершена
     */
    public synchronized Instant getEndTime() {
        return endTime;
    }

    /**
     * Возвращает сообщение о последней ошибке загрузки
     *
     * @return сообщение об ошибке или null при её отсутствии
     */
    public synchronized String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Начинает новую попытку загрузки, сбрасывая прогресс
     * и сохраняя время начала первой попытки
     *
     * @throws IllegalStateException если запуск недопустим
     *                               в текущем состоянии
     */
    public synchronized void startDownload() {
        if (status != DownloadStatus.QUEUED && status != DownloadStatus.RETRYING) {
            throw new IllegalStateException("Недопустимый переход между состояниями");
        }
        status = DownloadStatus.DOWNLOADING;
        attempts++;
        if (startTime == null) {
            startTime = Instant.now();
        }
        downloadedBytes = 0;
        totalBytes = -1;
        errorMessage = null;
    }

    /**
     * Устанавливает общий размер скачиваемого файла
     *
     * @param totalBytes размер файла в байтах или -1, если размер неизвестен
     * @throws IllegalStateException    если загрузка не выполняется
     * @throws IllegalArgumentException если размер файла некорректен
     */
    public synchronized void setTotalBytes(long totalBytes) {
        if (status != DownloadStatus.DOWNLOADING) {
            throw new IllegalStateException("Недопустимое состояние вызова");
        }

        if (totalBytes < -1 || (totalBytes != -1 && totalBytes < downloadedBytes)) {
            throw new IllegalArgumentException("Некорректный размер файла");
        }

        this.totalBytes = totalBytes;
    }

    /**
     * Обновляет количество скачанных байтов текущей попытки
     *
     * @param downloadedBytes общее количество скачанных байтов
     * @throws IllegalStateException    если загрузка не выполняется
     * @throws IllegalArgumentException если прогресс некорректен
     */
    public synchronized void updateProgress(long downloadedBytes) {
        if (status != DownloadStatus.DOWNLOADING) {
            throw new IllegalStateException("Недопустимвое состояние вызова");
        }
        if (downloadedBytes < 0) {
            throw new IllegalArgumentException("Количество скачанных байт отрицательное");
        }
        if (downloadedBytes < this.downloadedBytes) {
            throw new IllegalArgumentException("Количество скачанных байт стало меньше");
        }
        if (totalBytes != -1 && totalBytes < downloadedBytes) {
            throw new IllegalArgumentException("Скачано больше чем размер файла");
        }
        this.downloadedBytes = downloadedBytes;
    }

    /**
     * Возвращает текущий процент завершения загрузки
     *
     * @return процент загрузки от 0 до 100 или -1, если размер файла неизвестен
     */
    public synchronized double getProgress() {
        if (status == DownloadStatus.COMPLETED) {
            return 100.0;
        }

        if (totalBytes == -1) {
            return -1.0;
        }

        if (totalBytes == 0) {
            return 0.0;
        }

        return ProgressCalculator.calculate(downloadedBytes, totalBytes);
    }

    /**
     * Успешно завершает загрузку и фиксирует время завершения
     *
     * @throws IllegalStateException если загрузка не выполняется
     *                               или скачанный размер не совпадает с ожидаемым
     */
    public synchronized void complete() {
        if (status != DownloadStatus.DOWNLOADING) {
            throw new IllegalStateException("Недопустимвое состояние вызова");
        }
        if (totalBytes != -1 && totalBytes != downloadedBytes) {
            throw new IllegalStateException(
                    "Ошибка загрузки. Размер скачанного файла не совпадает с ожидаемым размером");
        }
        status = DownloadStatus.COMPLETED;
        endTime = Instant.now();
        errorMessage = null;
    }

    /**
     * Переводит задачу в состояние ожидания повторной попытки
     *
     * @param errorMessage описание причины повторной попытки
     * @throws IllegalStateException если загрузка не выполняется
     */
    public synchronized void retry(String errorMessage) {
        if (status != DownloadStatus.DOWNLOADING) {
            throw new IllegalStateException("Недопустимвое состояние вызова");
        }
        status = DownloadStatus.RETRYING;
        this.errorMessage = errorMessage;
    }

    /**
     * Завершает загрузку с ошибкой и фиксирует время завершения
     *
     * @param errorMessage описание причины ошибки
     * @throws IllegalStateException если переход в состояние
     *                               ошибки недопустим
     */
    public synchronized void fail(String errorMessage) {
        if (status != DownloadStatus.DOWNLOADING && status != DownloadStatus.RETRYING) {
            throw new IllegalStateException("Недопустимвое состояние вызова");
        }
        status = DownloadStatus.FAILED;
        this.errorMessage = errorMessage;
        endTime = Instant.now();
    }

    /**
     * Переводит задачу в состояние отменённой загрузки
     *
     * @throws IllegalStateException если состояние уже конечное
     */
    public synchronized void cancel() {
        if (status.isTerminal()) {
            throw new IllegalStateException("Недопустимвое состояние вызова");
        }
        status = DownloadStatus.CANCELLED;
        endTime = Instant.now();
        errorMessage = null;
    }

    /**
     * Возвращает продолжительность загрузки с момента начала
     * первой попытки, включая ожидание повторных попыток
     *
     * @return продолжительность загрузки или Duration.ZERO,
     *         если загрузка не начиналась
     */
    public synchronized Duration getDuration() {
        if (startTime == null && endTime == null) {
            return Duration.ZERO;
        }
        if (startTime != null && endTime == null) {
            return Duration.between(startTime, Instant.now());
        }
        if (startTime == null && endTime != null) {
            return Duration.ZERO;
        }
        return Duration.between(startTime, endTime);
    }

    /**
     * Создаёт снимок состояния загрузки
     *
     * @return неизменяемый снимок состояния загрузки
     */
    public synchronized DownloadSnapshot snapshot() {
        return new DownloadSnapshot(
                id,
                uri,
                fileName,
                status,
                downloadedBytes,
                totalBytes,
                attempts,
                startTime,
                endTime,
                errorMessage,
                getProgress(),
                getDuration());
    }

    /**
     * Устанавливает имя сохраняемого файла до начала загрузки
     *
     * @param fileName имя файла
     * @throws IllegalStateException    если задача уже не в очереди
     * @throws IllegalArgumentException если имя некорректно
     */
    public synchronized void setFileName(String fileName) {
        if (status != DownloadStatus.QUEUED) {
            throw new IllegalStateException("Нельзя изменить имя после выхода из очереди");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Некорректное имя файла");
        }

        this.fileName = fileName;
    }
}