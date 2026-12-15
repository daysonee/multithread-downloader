package ru.daysonee.downloader.exception;

import java.io.IOException;

/**
 * Исключение, возникающее при получении ошибочного HTTP ответа от сервера
 */
public class HttpDownloadException extends IOException {

    private final int statusCode;

    /**
     * Создает исключение с указанным кодом HTTP
     *
     * @param statusCode код ответа сервера
     */
    public HttpDownloadException(int statusCode) {
        super("Ошибка HTTP: " + statusCode);
        this.statusCode = statusCode;
    }

    /**
     * Возвращает код ответа сервера
     *
     * @return код HTTP
     */
    public int getStatusCode() {
        return statusCode;
    }
}