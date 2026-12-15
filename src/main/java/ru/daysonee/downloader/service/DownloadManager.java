package ru.daysonee.downloader.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.Map;
import java.util.HashMap;

import ru.daysonee.downloader.model.DownloadTask;
import ru.daysonee.downloader.model.DownloadSnapshot;
import ru.daysonee.downloader.model.DownloadStatus;
import java.util.List;
import java.util.Comparator;

/**
 * Управляет параллельным скачиванием файлов с ограничением количества рабочих
 * потоков
 */
public class DownloadManager implements AutoCloseable {
    private final ExecutorService executor;
    private final FileDownloader downloader;

    private record ManagedDownload(
            DownloadTask task,
            Future<DownloadSnapshot> future) {
    }

    private final Map<Integer, ManagedDownload> downloads = new HashMap<>();

    /**
     * Создает менеджер загрузок
     *
     * @param maxConcurrentDownloads максимальное количество одновременных загрузок
     */
    public DownloadManager(int maxConcurrentDownloads) {
        if (maxConcurrentDownloads <= 0) {
            throw new IllegalArgumentException("Количество потоков должно быть положительным");
        }
        this.executor = Executors.newFixedThreadPool(maxConcurrentDownloads);
        this.downloader = new FileDownloader();
    }

    /**
     * Добавляет задачу в пул потоков
     *
     * @param task   задача загрузки
     * @param target путь к сохраняемому файлу
     * @return объек для получения рузльтата задачи
     */
    public synchronized Future<DownloadSnapshot> submit(DownloadTask task, Path target) {

        if (downloads.containsKey(task.getId())) {
            throw new IllegalArgumentException("Загрузка с таким ID уже существует");
        }
        task.setFileName(target.getFileName().toString());
        Future<DownloadSnapshot> future = executor.submit(() -> execute(task, target));
        downloads.put(task.getId(), new ManagedDownload(task, future));
        return future;
    }

    /**
     * Обрабатывает прерывание рабочего потока
     *
     * @param task задача загрузки
     * @return снимок состояния задачи
     */
    private DownloadSnapshot handleInterruption(DownloadTask task) {

        synchronized (task) {
            if (!task.getStatus().isTerminal()) {
                task.cancel();
            }
        }
        Thread.currentThread().interrupt();
        return task.snapshot();
    }

    /**
     * Выполняет задачу загрузки в рабочем потоке c возможностью отмены и повторной
     * загрузки
     *
     * @param task   задача загрузки
     * @param target путь к сохраняемому файлу
     * @return снимок состояния загрузки
     */
    private DownloadSnapshot execute(DownloadTask task, Path target) {

        while (true) {

            synchronized (task) {
                if (task.getStatus().isTerminal()) {
                    return task.snapshot();
                }

                task.startDownload();
            }

            try {
                downloader.download(task, target);
                return task.snapshot();

            } catch (IOException e) {

                synchronized (task) {

                    if (task.getStatus().isTerminal()) {
                        return task.snapshot();
                    }

                    if (Thread.currentThread().isInterrupted()) {
                        task.cancel();
                        return task.snapshot();
                    }

                    if (!RetryPolicy.shouldRetry(e, task.getAttempts())) {
                        task.fail(e.getMessage());
                        return task.snapshot();
                    }

                    task.retry(e.getMessage());
                }

                try {
                    Thread.sleep(
                            RetryPolicy.getDelayMillis(task.getAttempts()));

                } catch (InterruptedException interruptedException) {
                    return handleInterruption(task);
                }

            } catch (InterruptedException e) {
                return handleInterruption(task);
            }
        }
    }

    /**
     * Отменяет загрузку по её идентификатору
     *
     * @param id идентификатор загрузки
     * @return true, если загрузка была отменена
     */
    public synchronized boolean cancel(int id) {
        ManagedDownload download = downloads.get(id);

        if (download == null) {
            return false;
        }

        DownloadTask task = download.task();

        synchronized (task) {
            if (task.getStatus().isTerminal()) {
                return false;
            }

            task.cancel();
            download.future().cancel(true);

            return true;
        }
    }

    /**
     * Закрывает пул потоков
     */
    @Override
    public void close() {
        try {
            executor.close();
        } finally {
            downloader.close();
        }
    }

    /**
     * Возвращает снимки состояний всех зарегистрированных загрузок, отсортированные по идентификатору
     *
     * @return список снимков загрузок
     */
    public synchronized List<DownloadSnapshot> getSnapshots() {
        return downloads.values().stream()
                .map(download -> download.task().snapshot())
                .sorted(Comparator.comparingInt(DownloadSnapshot::id))
                .toList();
    }
}
