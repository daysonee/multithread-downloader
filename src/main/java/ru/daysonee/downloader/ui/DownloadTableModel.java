package ru.daysonee.downloader.ui;

import java.util.List;
import javax.swing.table.AbstractTableModel;

import ru.daysonee.downloader.model.DownloadSnapshot;

/**
 * Модель таблицы загрузок
 */
public class DownloadTableModel extends AbstractTableModel {
    private final String[] columns = {
        "ID", "Имя файла", "Прогресс", "Статус"
    };

    private List<DownloadSnapshot> snapshots = List.of();

    /**
     * Обновляет данные таблицы
     * @param snapshots снимки состояний загрузок
     */
    public void setSnapshots(List<DownloadSnapshot> snapshots){
        int oldSize = this.snapshots.size();

        this.snapshots = List.copyOf(snapshots);

        if (oldSize == snapshots.size() && oldSize > 0) {
            fireTableRowsUpdated(0, oldSize - 1);
        } else {
            fireTableDataChanged();
        }
    }

    /**
     * Возвращает снимок загрузки по номеру строки
     * @param row номер строки
     * @return снимок состояния загрузки
     */
    public DownloadSnapshot getSnapshot(int row) {
        return snapshots.get(row);
    }

    @Override
    public int getRowCount() {
        return snapshots.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

        @Override
    public String getColumnName(int column) {
        return columns[column];
    }

     @Override
    public Class<?> getColumnClass(int column) {
        return switch (column) {
            case 0 -> Integer.class;
            case 2 -> Double.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int row, int column) {
        DownloadSnapshot snapshot = snapshots.get(row);

        return switch (column) {
            case 0 -> snapshot.id();
            case 1 -> snapshot.fileName();
            case 2 -> snapshot.progress();
            case 3 -> snapshot.status().getDescription();
            default -> throw new IndexOutOfBoundsException(
                    "Некорректный номер столбца");
        };
    }
}