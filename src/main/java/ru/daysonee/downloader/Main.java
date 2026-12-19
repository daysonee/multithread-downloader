package ru.daysonee.downloader;

import javax.swing.SwingUtilities;

import ru.daysonee.downloader.ui.MainWindow;

/**
 * Точка входа в приложение.
 */
public class Main {

    /**
     * Запускает графический интерфейс загрузчика
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {MainWindow window = new MainWindow();
        window.setVisible(true);
        });
    }
}