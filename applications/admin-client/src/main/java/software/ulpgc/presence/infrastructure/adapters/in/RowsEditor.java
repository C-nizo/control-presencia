package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

class RowsEditor<R extends JComponent> extends JPanel {
    private final JPanel content = Theme.transparent(new JPanel());
    private final List<R> rows = new ArrayList<>();
    private final FlatButton remove;
    private final IntFunction<R> factory;
    private final int minimum;

    RowsEditor(String name, String addText, int minimum, IntFunction<R> factory) {
        this.factory = factory;
        this.minimum = minimum;
        this.remove = FlatButton.secondary("Quitar último", "remove-" + name);
        Theme.transparent(this);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        add(content);
        add(Box.createVerticalStrut(6));
        add(buttons(FlatButton.secondary(addText, "add-" + name)));
        addRow();
        addRow();
    }

    List<R> rows() {
        return List.copyOf(rows);
    }

    private JPanel buttons(FlatButton add) {
        JPanel buttons = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        buttons.add(add);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(remove);
        add.addActionListener(event -> addRow());
        remove.addActionListener(event -> removeRow());
        return buttons;
    }

    private void addRow() {
        R row = factory.apply(rows.size() + 1);
        rows.add(row);
        content.add(row);
        changed();
    }

    private void removeRow() {
        content.remove(rows.removeLast());
        changed();
    }

    private void changed() {
        remove.setEnabled(rows.size() > minimum);
        revalidate();
        repaint();
    }
}
