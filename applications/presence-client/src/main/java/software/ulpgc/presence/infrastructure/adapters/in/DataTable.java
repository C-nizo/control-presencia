package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;

class DataTable<T> extends JTable {
    private static final int ROW_HEIGHT = 34;
    private static final int MINIMUM_WIDTH = 145;
    private final Function<T, List<String>> cells;
    private List<T> items = List.of();
    private Map<String, Color> highlights = Map.of();

    DataTable(String name, Function<T, List<String>> cells, String... columns) {
        super(new DefaultTableModel(columns, 0));
        this.cells = cells;
        setName(name);
        setFont(Theme.font(Font.PLAIN, 14));
        setForeground(Theme.TEXT);
        setSelectionBackground(new Color(0xDCE8F5));
        setSelectionForeground(Theme.TEXT);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setRowHeight(ROW_HEIGHT);
        setShowVerticalLines(false);
        setGridColor(Theme.BACKGROUND);
        setIntercellSpacing(new Dimension(0, 1));
        setFillsViewportHeight(true);
        setDefaultRenderer(Object.class, new PaddedRenderer(Theme.SURFACE, Font.PLAIN));
        getTableHeader().setDefaultRenderer(new PaddedRenderer(Theme.BACKGROUND, Font.BOLD));
        getTableHeader().setPreferredSize(new Dimension(0, ROW_HEIGHT));
        getTableHeader().setReorderingAllowed(false);
    }

    DataTable<T> highlighting(Map<String, Color> colors) {
        highlights = Map.copyOf(colors);
        return this;
    }

    int showItems(List<T> shown) {
        Optional<T> previous = selected();
        items = List.copyOf(shown);
        DefaultTableModel rows = (DefaultTableModel) getModel();
        rows.setRowCount(0);
        items.forEach(item -> rows.addRow(cells.apply(item).toArray()));
        IntStream.range(0, getColumnCount()).forEach(this::fitColumn);
        previous.map(items::indexOf).filter(row -> row >= 0).ifPresent(row -> setRowSelectionInterval(row, row));
        return items.size();
    }

    Optional<T> selected() {
        return Optional.of(getSelectedRow()).filter(row -> row >= 0).map(items::get);
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        int row = rowAtPoint(event.getPoint());
        return row < 0 ? null : getValueAt(row, columnAtPoint(event.getPoint())).toString();
    }

    private void fitColumn(int column) {
        int width = IntStream.range(0, getRowCount()).map(row -> widthOf(getCellRenderer(row, column), getValueAt(row, column), column)).max().orElse(0);
        TableColumn fitted = getColumnModel().getColumn(column);
        int header = widthOf(getTableHeader().getDefaultRenderer(), fitted.getHeaderValue(), column);
        fitted.setPreferredWidth(Math.max(width, header));
        fitted.setMinWidth(column == getColumnCount() - 1 ? 0 : Math.min(MINIMUM_WIDTH, Math.max(width, header)));
    }

    private int widthOf(TableCellRenderer renderer, Object value, int column) {
        return renderer.getTableCellRendererComponent(this, value, false, false, 0, column).getPreferredSize().width + 2;
    }

    private class PaddedRenderer extends DefaultTableCellRenderer {
        private final Color fill;
        private final int style;

        PaddedRenderer(Color fill, int style) {
            this.fill = fill;
            this.style = style;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            JLabel cell = (JLabel) super.getTableCellRendererComponent(table, value, selected, false, row, column);
            cell.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            cell.setFont(Theme.font(highlights.containsKey(cell.getText()) ? Font.BOLD : style, 14));
            cell.setBackground(selected ? table.getSelectionBackground() : fill);
            cell.setForeground(highlights.getOrDefault(cell.getText(), Theme.TEXT));
            return cell;
        }
    }
}
