package ru.daysonee.downloader.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class DownloadStatusTest {

    @ParameterizedTest
    @EnumSource(value = DownloadStatus.class, names = { "COMPLETED", "FAILED", "CANCELLED" })
    void shouldRecognizeTerminalStatuses(DownloadStatus status) {
        assertTrue(status.isTerminal());
    }

    @ParameterizedTest
    @EnumSource(value = DownloadStatus.class, names = { "QUEUED", "DOWNLOADING", "RETRYING" })
    void shouldRecognizeNonTerminalStatuses(DownloadStatus status) {
        assertFalse(status.isTerminal());
    }

    @ParameterizedTest
    @CsvSource({
            "QUEUED, В очереди",
            "DOWNLOADING, Скачивается",
            "COMPLETED, Завершено",
            "CANCELLED, Отменено",
            "RETRYING, Повторная попытка",
            "FAILED, Ошибка"
    })
    void shouldReturnCorrectDescription(
            DownloadStatus status, String expectedDescription) {

        assertEquals(expectedDescription, status.getDescription());
    }
}
