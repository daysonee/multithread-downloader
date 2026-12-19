package ru.daysonee.downloader.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.text.ParseException;

import javax.swing.*;

import ru.daysonee.downloader.model.DownloadTask;
import ru.daysonee.downloader.model.DownloadSnapshot;
import ru.daysonee.downloader.model.DownloadStatus;
import ru.daysonee.downloader.service.DownloadManager;
import ru.daysonee.downloader.service.ReportService;
import ru.daysonee.downloader.util.DownloadPaths;
import ru.daysonee.downloader.util.UrlFileReader;

/**
 * Главное окно загрузчика файлов
 */
public class MainWindow extends JFrame {

    private final DownloadTableModel tableModel = new DownloadTableModel();
    private final JTable table = new JTable(tableModel);
    private final JButton openButton = new JButton("Открыть URL");
    private final JButton directoryButton = new JButton("Выбрать папку");
    private final JButton startButton = new JButton("Скачать");
    private final JButton cancelButton = new JButton("Отменить выбранное");
    private final JButton reportButton = new JButton("Сохранить отчёт");
    private final JSpinner threadSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 32, 1));
    private final JLabel directoryLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final ReportService reportService = new ReportService();
    private final Timer timer;
    private List<DownloadTask> tasks = List.of();
    private Path directory = Path.of("downloads").toAbsolutePath();
    private DownloadManager manager;

    /**
     * Создает и настраивает главное окно приложения
     */
    public MainWindow() {
        super("Многопоточный загрузчик файлов");

        setSize(950, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        initLayout();
        initListeners();

        timer = new Timer(200, e -> refresh());
        timer.start();

        refresh();
    }

    /**
     * Настраивает расположение элементов интерфейса
     */
    private void initLayout() {
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new BorderLayout());
        JPanel filePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        filePanel.add(openButton);
        filePanel.add(directoryButton);
        filePanel.add(reportButton);

        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        controlPanel.add(new JLabel("Количество потоков:"));
        controlPanel.add(threadSpinner);
        controlPanel.add(startButton);
        controlPanel.add(cancelButton);

        topPanel.add(filePanel, BorderLayout.NORTH);
        topPanel.add(controlPanel, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(350);
        table.getColumnModel().getColumn(2).setPreferredWidth(180);
        table.getColumnModel().getColumn(3).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setCellRenderer(new ProgressBarRenderer());

        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.add(directoryLabel);
        bottomPanel.add(statusLabel);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(bottomPanel, BorderLayout.SOUTH);
    }

    /**
     * Регистрирует обработчики событий интерфейса
     */
    private void initListeners() {
        openButton.addActionListener(e -> openUrls());
        directoryButton.addActionListener(e -> chooseDirectory());
        startButton.addActionListener(e -> startDownloads());
        cancelButton.addActionListener(e -> cancelSelected());
        reportButton.addActionListener(e -> saveReport());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeApplication();
            }
        });
    }

    /**
     * Загружает список URL из выбранного текстового файла
     */
    private void openUrls() {
        JFileChooser chooser = new JFileChooser();

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            List<DownloadTask> newTasks = UrlFileReader.read(
                    chooser.getSelectedFile().toPath());

            if (manager != null) {
                closeManagerAsync(manager);
                manager = null;
            }

            tasks = newTasks;
            table.clearSelection();

            refresh();

        } catch (IOException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Дает выбрать директорию сохранения файлов
     */
    private void chooseDirectory() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            directory = chooser.getSelectedFile().toPath();
            refresh();
        }
    }

    /**
     * Запускает параллельное скачивание файлов
     */
    private void startDownloads() {
        if (tasks.isEmpty() || manager != null) {
            return;
        }

        try {
            threadSpinner.commitEdit();
        } catch (ParseException e) {
            showError("Некорректное количество потоков");
            return;
        }

        int threads = (Integer) threadSpinner.getValue();
        manager = new DownloadManager(threads);

        for (DownloadTask task : tasks) {
            Path target = DownloadPaths.createTarget(directory, task);
            manager.submit(task, target);
        }
        refresh();
    }

    /**
     * Отменяет загрузку, выбранную в таблице
     */
    private void cancelSelected() {
        int row = table.getSelectedRow();
        if (row == -1 || manager == null) {
            return;
        }

        int modelRow = table.convertRowIndexToModel(row);
        DownloadSnapshot snapshot = tableModel.getSnapshot(modelRow);
        manager.cancel(snapshot.id());

        refresh();
    }

    /**
     * Сохраняет итоговый отчет о загрузках
     */
    private void saveReport() {
        if (manager == null) {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("download-report.txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path path = chooser.getSelectedFile().toPath();
        if (java.nio.file.Files.exists(path)) {
            int answer = JOptionPane.showConfirmDialog(
                    this,
                    "Файл уже существует. Перезаписать?",
                    "Подтверждение",
                    JOptionPane.YES_NO_OPTION);

            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            reportService.save(manager.getSnapshots(), path);

            JOptionPane.showMessageDialog(this, "Отчёт успешно сохранён");

        } catch (IOException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Обновляет таблицу, статистику и состояние кнопок
     */
    private void refresh() {
        List<DownloadSnapshot> snapshots;

        if (manager == null) {
            snapshots = tasks.stream().map(DownloadTask::snapshot).toList();
        } else {
            snapshots = manager.getSnapshots();
        }

        tableModel.setSnapshots(snapshots);

        long completed = countStatus(snapshots, DownloadStatus.COMPLETED);
        long failed = countStatus(snapshots, DownloadStatus.FAILED);
        long cancelled = countStatus(snapshots, DownloadStatus.CANCELLED);
        long queued = countStatus(snapshots, DownloadStatus.QUEUED);
        long active = countStatus(snapshots, DownloadStatus.DOWNLOADING) + countStatus(snapshots, DownloadStatus.RETRYING);
        boolean running = manager != null && snapshots.stream().anyMatch(s -> !s.status().isTerminal());
        directoryLabel.setText("Папка: " + directory);
        statusLabel.setText(
                "Всего: " + snapshots.size()
                        + " | Завершено: " + completed
                        + " | Ошибок: " + failed
                        + " | Отменено: " + cancelled
                        + " | Активно: " + active
                        + " | В очереди: " + queued);

        openButton.setEnabled(!running);
        directoryButton.setEnabled(!running);
        threadSpinner.setEnabled(!running);
        startButton.setEnabled(manager == null && !tasks.isEmpty());
        cancelButton.setEnabled(running);
        reportButton.setEnabled(manager != null && !running);
    }

    /**
     * Подсчитывает загрузки с указанным статусом
     *
     * @param snapshots снимки состояний загрузок
     * @param status    искомый статус
     * @return количество загрузок
     */
    private long countStatus(List<DownloadSnapshot> snapshots,DownloadStatus status) {
        return snapshots.stream().filter(s -> s.status() == status).count();
    }

    /**
     * Отображает сообщение об ошибке
     *
     * @param message текст сообщения
     */
    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Ошибка",
                JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Закрывает менеджер вне потока интерфейса
     *
     * @param manager закрываемый менеджер загрузок
     */
    private void closeManagerAsync(DownloadManager manager) {
        new Thread(manager::close, "manager-close").start();
    }

    /**
     * Отменяет незавершенные загрузки и закрывает приложение
     */
    private void closeApplication() {
        timer.stop();

        if (manager != null) {
            for (DownloadSnapshot snapshot : manager.getSnapshots()) {
                if (!snapshot.status().isTerminal()) {
                    manager.cancel(snapshot.id());
                }
            }
            closeManagerAsync(manager);
        }
        dispose();
    }
}