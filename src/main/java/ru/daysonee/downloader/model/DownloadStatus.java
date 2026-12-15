package ru.daysonee.downloader.model;

/**
 * Возможные состояния загрузки файла
 */
public enum DownloadStatus {

    QUEUED("В очереди"),
    DOWNLOADING("Скачивается"),
    CANCELLED("Отменено"),
    RETRYING("Повторная попытка"),
    FAILED("Ошибка"),
    COMPLETED("Завершено");

    private final String description;

    DownloadStatus(String description) {
        this.description = description;
    }

    /**
     * состояние загрузки конечное или нет
     * @return true если состояние загрузки конечное
     */
    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }

    /**
     * дает текстовое описание состояния загрузки
     * @return описание состояния
     */
    public String getDescription() {
        return description;
    }
}