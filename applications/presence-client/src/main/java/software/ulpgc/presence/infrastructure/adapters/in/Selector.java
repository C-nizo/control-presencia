package software.ulpgc.presence.infrastructure.adapters.in;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

class Selector<T> extends JComboBox<Selector.Choice<T>> {
    private static final int HEIGHT = 36;
    private final Function<T, String> text;

    Selector(String name, Function<T, String> text) {
        this.text = text;
        setName(name);
        setFont(Theme.font(Font.PLAIN, 15));
        setMaximumRowCount(12);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(super.getPreferredSize().width, HEIGHT);
    }

    void showChoices(List<T> values) {
        DefaultComboBoxModel<Choice<T>> choices = new DefaultComboBoxModel<>();
        values.stream().map(value -> new Choice<>(value, text.apply(value))).forEach(choices::addElement);
        choices.setSelectedItem(matching(choices));
        setModel(choices);
    }

    Optional<T> selected() {
        return Optional.ofNullable(getItemAt(getSelectedIndex())).map(Choice::value);
    }

    T required(String message) {
        return selected().orElseThrow(() -> new InvalidInputException(message));
    }

    private Choice<T> matching(DefaultComboBoxModel<Choice<T>> choices) {
        Object previous = getSelectedItem();
        for (int i = 0; i < choices.getSize(); i++) {
            if (previous != null && choices.getElementAt(i).text().equals(previous.toString())) return choices.getElementAt(i);
        }
        return null;
    }

    record Choice<T>(T value, String text) {
        @Override
        public String toString() {
            return text;
        }
    }
}
