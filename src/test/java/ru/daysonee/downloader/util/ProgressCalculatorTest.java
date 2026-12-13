package ru.daysonee.downloader.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * модульные тесты калькулятора прогресса загрузки
 */
class ProgressCalculatorTest {

    private static final double DELTA = 0.0001;

    @Test
    void shouldReturnZeroForNotStartedDownload() {
        assertEquals(0.0, ProgressCalculator.calculate(0, 1000), DELTA);
    }

    @Test
    void shouldReturnFiftyPercentForHalfDownload() {
        assertEquals(50.0, ProgressCalculator.calculate(500, 1000), DELTA);
    }

    @Test
    void shouldReturnHundredForCompletedDownload() {
        assertEquals(100.0, ProgressCalculator.calculate(1000, 1000), DELTA);
    }

    @Test
    void shouldCalculateFractionalProgress() {
        assertEquals(12.5, ProgressCalculator.calculate(1, 8), DELTA);
    }

    @Test
    void shouldRejectZeroTotalSize() {
        assertThrows(IllegalArgumentException.class,
                () -> ProgressCalculator.calculate(0, 0));
    }

    @Test
    void shouldRejectNegativeTotalSize() {
        assertThrows(IllegalArgumentException.class,
                () -> ProgressCalculator.calculate(0, -1000));
    }

    @Test
    void shouldRejectNegativeDownloadedBytes() {
        assertThrows(IllegalArgumentException.class,
                () -> ProgressCalculator.calculate(-100, 1000));
    }

    @Test
    void shouldRejectDownloadedBytesExceedingTotal() {
        assertThrows(IllegalArgumentException.class,
                () -> ProgressCalculator.calculate(1500, 1000));
    }

    @Test
    void shouldSupportLargeFiles() {
        assertEquals(50.0,
                ProgressCalculator.calculate(3_000_000_000L, 6_000_000_000L),
                DELTA);
    }
}