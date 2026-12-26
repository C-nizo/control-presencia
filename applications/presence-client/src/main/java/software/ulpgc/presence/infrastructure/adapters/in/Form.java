package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

class Form extends JPanel {
    static final int WIDTH = 300;
    private int rows = 0;

    Form(String title) {
        super(new GridBagLayout());
        Theme.card(this);
        place(Theme.label(title, Font.BOLD, 18, Theme.TEXT), 0, GridBagConstraints.HORIZONTAL);
    }

    Form field(String text, JComponent field) {
        place(Theme.labelFor(text, field), 10, GridBagConstraints.HORIZONTAL);
        place(field, 4, GridBagConstraints.HORIZONTAL);
        return this;
    }

    Form item(JComponent component) {
        place(component, 10, GridBagConstraints.HORIZONTAL);
        return this;
    }

    Form compact(JComponent component) {
        place(component, 10, GridBagConstraints.NONE);
        return this;
    }

    Form actions(FlatButton... buttons) {
        JPanel row = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        for (FlatButton button : buttons) {
            row.add(button);
            row.add(Box.createHorizontalStrut(10));
        }
        place(row, 14, GridBagConstraints.NONE);
        return this;
    }

    Form hint(String text) {
        WrappingText hint = new WrappingText("hint", WIDTH, Font.PLAIN, 13, Theme.MUTED);
        hint.setText(text);
        place(hint, 6, GridBagConstraints.HORIZONTAL);
        return this;
    }

    private void place(Component component, int gap, int fill) {
        add(component, new GridBagConstraints(0, rows++, 1, 1, 1, 0, GridBagConstraints.WEST, fill, new Insets(gap, 0, 0, 0), 0, 0));
    }
}
