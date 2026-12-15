package ru.daysonee.downloader.service;

import java.io.IOException;
import java.nio.file.FileSystemException;

import ru.daysonee.downloader.exception.HttpDownloadException;

/**
 * Правила повторных попыток загрузки
 */
public class RetryPolicy {
    public static final int MAX_ATTEMPTS = 3;

    /**
     * Решает нужна ли повторная попытка загрузки
     *
     * @param exception возникшее исключение
     * @param attempts  количество выполненных попыток
     * @return true если загрузку можно повторить
     */
    public static boolean shouldRetry(IOException exception, int attempts) {
        if (attempts >= MAX_ATTEMPTS) {
            return false;
        }

        if (exception instanceof HttpDownloadException httpException) {
            int code = httpException.getStatusCode();

            return code == 408 || code == 429 || code == 500 || code == 502 || code == 503 || code == 504;

        }

        if (exception instanceof FileSystemException) {
            return false;
        }
        return true;
    }

    /**
     * Вычисляет задержку перед следующей попыткой
     *
     * @param attempts количество выполненных попыток
     * @return задержка в миллисекундах
     */
    public static long getDelayMillis(int attempts) {
        return 1000L * (1L << (attempts - 1));
    }
}
