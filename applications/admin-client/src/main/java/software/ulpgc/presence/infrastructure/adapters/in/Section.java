package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

abstract class Section extends JPanel {
    private static final int SCROLL_STEP = 16;
    private final String title;

    Section(String title) {
        super(new BorderLayout(20, 18));
        this.title = title;
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));
    }

    abstract void refresh();

    String title() {
        return title;
    }

    void arrange(String description, JComponent listing, JComponent... forms) {
        add(heading(description), BorderLayout.NORTH);
        add(listing, BorderLayout.CENTER);
        add(sideOf(forms), BorderLayout.EAST);
    }

    private JPanel heading(String description) {
        JPanel heading = Theme.transparent(new JPanel());
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.label(title, Font.BOLD, 24, Theme.TEXT));
        heading.add(Box.createVerticalStrut(2));
        heading.add(Theme.label(description, Font.PLAIN, 14, Theme.MUTED));
        return heading;
    }

    private JScrollPane sideOf(JComponent... forms) {
        JPanel column = Theme.transparent(new JPanel());
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        for (JComponent form : forms) {
            form.setAlignmentX(LEFT_ALIGNMENT);
            column.add(form);
            column.add(Box.createVerticalStrut(16));
        }
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BACKGROUND);
        top.add(column, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(top.getPreferredSize().width + getVerticalScrollBar().getPreferredSize().width, 0);
            }
        };
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(SCROLL_STEP);
        return scroll;
    }
}
