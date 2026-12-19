package ru.daysonee.downloader.ui;

import java.awt.Component;
import java.util.Locale;

import javax.swing.JProgressBar;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/**
 * Отображает прогресс загрузки в виде полосы заполнения
 */
public class ProgressBarRenderer extends JProgressBar implements TableCellRenderer {

    public ProgressBarRenderer() {
        super(0, 100);
        setStringPainted(true);
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table,
            Object value,
            boolean isSelected,
            boolean hasFocus,
            int row,
            int column) {
        double progress = ((Number) value).doubleValue();

        if (progress < 0) {
            setValue(0);
            DownloadTableModel model = (DownloadTableModel) table.getModel();

            long bytes = model.getSnapshot(
                    table.convertRowIndexToModel(row))
                    .downloadedBytes();

            setString(bytes + " байт");
        } else {
            setValue((int) Math.round(progress));
            setString(String.format(
                    Locale.ROOT, "%.1f%%", progress));
        }

        return this;
    }
}
