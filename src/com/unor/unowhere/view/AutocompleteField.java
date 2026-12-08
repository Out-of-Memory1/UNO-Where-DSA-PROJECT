package com.unor.unowhere.view;

import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.controller.SearchEntry;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * A search field with a live suggestion drop-down powered by the Trie
 * (Objective 2). Every keystroke asks the controller for suggestions; the
 * trie answers in O(length typed), so the list is rebuilt on each character.
 *
 * Keyboard: Down / Up move through the list, Enter accepts, Escape closes.
 */
public class AutocompleteField extends JPanel {

    private static final long serialVersionUID = 1L;

    private final NavigationController controller;
    private final String placeholder;
    private final JTextField textField = new JTextField() {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty()) {
                Graphics2D g = (Graphics2D) graphics.create();
                Ui.smooth(g);
                g.setColor(Ui.MUTED);
                g.setFont(Ui.BODY);
                g.drawString(placeholder, getInsets().left, getHeight() / 2 + 5);
                g.dispose();
            }
        }
    };
    private final DefaultListModel<SearchEntry> listModel = new DefaultListModel<>();
    private final JList<SearchEntry> suggestionList = new JList<>(listModel);
    private final JPopupMenu popup = new JPopupMenu();

    private SearchEntry selectedEntry;
    private Runnable selectionListener;
    private boolean updatingProgrammatically = false;

    public AutocompleteField(NavigationController controller, String placeholder) {
        super(new BorderLayout());
        this.controller = controller;
        this.placeholder = placeholder == null ? "" : placeholder;
        setOpaque(false);

        textField.setFont(Ui.BODY_BOLD);
        textField.setForeground(Ui.TEXT);
        textField.setOpaque(false);
        textField.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        add(textField, BorderLayout.CENTER);

        suggestionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        suggestionList.setCellRenderer(new SuggestionRenderer());
        suggestionList.setFixedCellHeight(38);
        JScrollPane scroll = new JScrollPane(suggestionList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        popup.add(scroll);
        popup.setBorder(BorderFactory.createLineBorder(Ui.BORDER));
        popup.setFocusable(false); // keeps the caret in the text field while typing
        wireEvents();
    }

    private void wireEvents() {
        textField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                onTextChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                onTextChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                onTextChanged();
            }
        });
        textField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                if (!popup.isVisible()) {
                    return;
                }
                switch (event.getKeyCode()) {
                    case KeyEvent.VK_DOWN:
                        moveSelection(1);
                        event.consume();
                        break;
                    case KeyEvent.VK_UP:
                        moveSelection(-1);
                        event.consume();
                        break;
                    case KeyEvent.VK_ENTER:
                        if (suggestionList.getSelectedValue() != null) {
                            accept(suggestionList.getSelectedValue());
                            event.consume();
                        }
                        break;
                    case KeyEvent.VK_ESCAPE:
                        popup.setVisible(false);
                        event.consume();
                        break;
                    default:
                        break;
                }
            }
        });
        suggestionList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                SearchEntry entry = suggestionList.getSelectedValue();
                if (entry != null) {
                    accept(entry);
                }
            }
        });
        textField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                popup.setVisible(false);
            }
        });
    }

    private void onTextChanged() {
        if (updatingProgrammatically) {
            return;
        }
        selectedEntry = null; // typing by hand invalidates a previously picked suggestion
        refreshSuggestions();
    }

    private void refreshSuggestions() {
        List<SearchEntry> matches = controller.suggest(textField.getText());
        listModel.clear();
        for (SearchEntry entry : matches) {
            listModel.addElement(entry);
        }
        if (matches.isEmpty() || !textField.isShowing()) {
            popup.setVisible(false);
            return;
        }
        suggestionList.setSelectedIndex(0);
        int rows = Math.min(matches.size(), 5);
        int width = Math.max(getWidth(), 240);
        popup.setPopupSize(new Dimension(width, rows * 38 + 4));
        popup.show(this, 0, getHeight() + 6);
        SwingUtilities.invokeLater(textField::requestFocusInWindow);
    }

    private void moveSelection(int delta) {
        int size = listModel.getSize();
        if (size == 0) {
            return;
        }
        int next = (suggestionList.getSelectedIndex() + delta + size) % size; // wrap around
        suggestionList.setSelectedIndex(next);
        suggestionList.ensureIndexIsVisible(next);
    }

    private void accept(SearchEntry entry) {
        setSelectedEntry(entry);
        popup.setVisible(false);
        if (selectionListener != null) {
            selectionListener.run();
        }
    }

    // ------------------------------------------------------------- public API
    public void setSelectedEntry(SearchEntry entry) {
        selectedEntry = entry;
        updatingProgrammatically = true;
        textField.setText(entry == null ? "" : entry.name());
        textField.setCaretPosition(0);
        updatingProgrammatically = false;
    }

    /** The suggestion the user picked, or null when the text was typed freely. */
    public SearchEntry getSelectedEntry() {
        return selectedEntry;
    }

    public String getText() {
        return textField.getText();
    }

    public void setText(String text) {
        textField.setText(text == null ? "" : text);
    }

    public void clear() {
        setSelectedEntry(null);
        hideSuggestions();
    }

    public void hideSuggestions() {
        popup.setVisible(false);
    }

    public void setSelectionListener(Runnable listener) {
        this.selectionListener = listener;
    }

    public JTextField getTextField() {
        return textField;
    }

    /** Draws each suggestion as a bold name above a grey type-and-code line. */
    private static final class SuggestionRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index,
                    isSelected, cellHasFocus);
            if (value instanceof SearchEntry) {
                SearchEntry entry = (SearchEntry) value;
                String sub = isSelected ? "#DCE8F5" : "#5B6B7F";
                label.setText("<html><b>" + Ui.escape(entry.name()) + "</b><br><font size=2 color='"
                        + sub + "'>" + Ui.escape(entry.subtitle()) + "</font></html>");
            }
            label.setBackground(isSelected ? Ui.NAVY : Ui.CARD);
            label.setForeground(isSelected ? java.awt.Color.WHITE : Ui.TEXT);
            label.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
            return label;
        }
    }
}
