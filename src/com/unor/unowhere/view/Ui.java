package com.unor.unowhere.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/**
 * One place for every colour, font and reusable widget of the interface.
 * The palette follows the GUI requirement mock-ups: deep navy primary
 * buttons, an amber accent and white rounded cards on a pale background.
 */
public final class Ui {

    private Ui() {
    }

    // ------------------------------------------------------------------ colours
    public static final Color NAVY = new Color(0x0F, 0x2D, 0x4F);
    public static final Color NAVY_LIGHT = new Color(0x1F, 0x4E, 0x82);
    public static final Color AMBER = new Color(0xF4, 0xB4, 0x00);
    public static final Color AMBER_SOFT = new Color(0xFF, 0xF4, 0xD6);
    public static final Color BACKGROUND = new Color(0xF2, 0xF5, 0xF9);
    public static final Color CARD = Color.WHITE;
    public static final Color FIELD = new Color(0xF2, 0xF5, 0xF9);
    public static final Color BORDER = new Color(0xDC, 0xE3, 0xEC);
    public static final Color TEXT = new Color(0x13, 0x23, 0x3A);
    public static final Color MUTED = new Color(0x5B, 0x6B, 0x7F);
    public static final Color ERROR = new Color(0xC6, 0x28, 0x28);
    public static final Color SUCCESS = new Color(0x2E, 0x7D, 0x32);
    public static final Color DISABLED = new Color(0xB8, 0xC2, 0xCE);

    // map palette
    public static final Color MAP_LAND = new Color(0xEE, 0xEB, 0xE2);
    public static final Color MAP_OUTSIDE = new Color(0xF7, 0xF6, 0xF2);
    public static final Color MAP_WATER = new Color(0xA9, 0xCB, 0xEC);
    public static final Color MAP_GREEN = new Color(0xCF, 0xDF, 0xB4);
    public static final Color MAP_FIELD = new Color(0xB9, 0xD3, 0x96);
    public static final Color MAP_TRACK = new Color(0xF0, 0xD9, 0xAE);
    public static final Color MAP_BUILDING = new Color(0xD3, 0xD9, 0xE2);
    public static final Color MAP_CONTEXT = new Color(0xE2, 0xE4, 0xE7);
    public static final Color MAP_WALKWAY = new Color(0x9A, 0xA8, 0xB8);
    public static final Color ROUTE = NAVY_LIGHT;
    public static final Color ROUTE_GLOW = new Color(0xF4, 0xB4, 0x00, 170);

    // -------------------------------------------------------------------- fonts
    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 24);
    public static final Font HEADING = new Font("SansSerif", Font.BOLD, 15);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BODY_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font SMALL = new Font("SansSerif", Font.PLAIN, 11);
    public static final Font SMALL_BOLD = new Font("SansSerif", Font.BOLD, 11);
    public static final Font TINY_CAPS = new Font("SansSerif", Font.BOLD, 10);
    public static final Font METRIC = new Font("SansSerif", Font.BOLD, 18);

    /** Turns on anti-aliasing for shapes and text. */
    public static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    // ------------------------------------------------------------- rounded card
    /** A panel painted as a rounded rectangle with an optional border. */
    public static class RoundedPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final int radius;
        private Color fill;
        private Color outline;

        public RoundedPanel(LayoutManager layout, int radius, Color fill, Color outline) {
            super(layout);
            this.radius = radius;
            this.fill = fill;
            this.outline = outline;
            setOpaque(false);
        }

        public void setColors(Color newFill, Color newOutline) {
            this.fill = newFill;
            this.outline = newOutline;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            smooth(g);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (outline != null) {
                g.setColor(outline);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** A white card with padding, used for every content block. */
    public static RoundedPanel card(LayoutManager layout) {
        RoundedPanel card = new RoundedPanel(layout, 18, CARD, BORDER);
        card.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        return card;
    }

    // ------------------------------------------------------------------ buttons
    /** A button that paints itself as a filled rounded rectangle. */
    public static class PillButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final Color fill;
        private final Color outline;

        public PillButton(String text, Color fill, Color textColor, Color outline, Font font) {
            super(text);
            this.fill = fill;
            this.outline = outline;
            setFont(font);
            setForeground(textColor);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            smooth(g);
            Color base = isEnabled() ? fill : DISABLED;
            if (getModel().isPressed() && isEnabled()) {
                base = base.darker();
            } else if (getModel().isRollover() && isEnabled()) {
                base = blend(base, Color.WHITE, 0.08f);
            }
            g.setColor(base);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            if (outline != null) {
                g.setColor(outline);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /**
     * An On/Off switch for the accessibility filters. It is a JToggleButton, so
     * it takes keyboard focus and Space toggles it; the accessible name and the
     * "On"/"Off" text let screen readers and screenshots show its state.
     */
    public static class ToggleSwitch extends javax.swing.JToggleButton {
        private static final long serialVersionUID = 1L;

        public ToggleSwitch(String accessibleName) {
            super("Off");
            setFont(SMALL_BOLD);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            setPreferredSize(new java.awt.Dimension(64, 30));
            getAccessibleContext().setAccessibleName(accessibleName);
            addItemListener(event -> setText(isSelected() ? "On" : "Off"));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            smooth(g);
            boolean on = isSelected();
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            g.setColor(on ? NAVY : FIELD);
            g.fillRoundRect(0, 0, w, h, h, h);
            g.setColor(on ? NAVY : BORDER);
            g.drawRoundRect(0, 0, w, h, h, h);
            int knob = h - 6;
            int knobX = on ? w - knob - 3 : 3;
            g.setColor(on ? AMBER : Color.WHITE);
            g.fillOval(knobX, 3, knob, knob);
            g.setColor(on ? NAVY : BORDER);
            g.drawOval(knobX, 3, knob, knob);
            if (hasFocus()) {
                g.setColor(AMBER);
                g.drawRoundRect(1, 1, w - 2, h - 2, h - 2, h - 2);
            }
            g.setFont(getFont());
            g.setColor(on ? Color.WHITE : MUTED);
            String text = on ? "On" : "Off";
            int textWidth = g.getFontMetrics().stringWidth(text);
            int textX = on ? 9 : w - textWidth - 9;
            int textY = (h + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2 + 1;
            g.drawString(text, textX, textY);
            g.dispose();
        }
    }

    public static PillButton primaryButton(String text) {
        PillButton button = new PillButton(text, NAVY, Color.WHITE, null, HEADING);
        button.setBorder(BorderFactory.createEmptyBorder(13, 18, 13, 18));
        return button;
    }

    public static PillButton secondaryButton(String text) {
        return new PillButton(text, CARD, NAVY, BORDER, BODY_BOLD);
    }

    /** A small rounded "chip" used for quick picks and route facts. */
    public static PillButton chip(String text) {
        PillButton chip = new PillButton(text, FIELD, TEXT, BORDER, SMALL);
        chip.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        return chip;
    }

    /** A non-clickable badge such as "EST. 1941" or "Offline". */
    public static JLabel badge(String text, Color fill, Color textColor) {
        JLabel label = new JLabel(text) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                smooth(g);
                g.setColor(fill);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        label.setFont(SMALL_BOLD);
        label.setForeground(textColor);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        return label;
    }

    // ------------------------------------------------------------------- labels
    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /** Small capital section caption, e.g. "STARTING FROM". */
    public static JLabel caption(String text) {
        return label(text.toUpperCase(), TINY_CAPS, MUTED);
    }

    /** Wraps text in HTML so a JLabel breaks it across lines at the given width. */
    public static String wrap(String text, int widthPixels) {
        return "<html><body style='width:" + widthPixels + "px'>" + escape(text) + "</body></html>";
    }

    public static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">","&gt;");
    }

    /** A borderless text field that shows grey hint text while it is empty. */
    public static javax.swing.JTextField placeholderField(String hint) {
        return new javax.swing.JTextField() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (getText().isEmpty()) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    smooth(g);
                    g.setColor(MUTED);
                    g.setFont(getFont());
                    g.drawString(hint, getInsets().left, getHeight() / 2 + 5);
                    g.dispose();
                }
            }
        };
    }

    /** Fixes the preferred height of a component while letting it stretch horizontally. */
    public static <T extends JComponent> T fixedHeight(T component, int height) {
        component.setPreferredSize(new Dimension(component.getPreferredSize().width, height));
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return component;
    }

    static Color blend(Color a, Color b, float amount) {
        float keep = 1f - amount;
        return new Color(Math.round(a.getRed() * keep + b.getRed() * amount),
                Math.round(a.getGreen() * keep + b.getGreen() * amount),
                Math.round(a.getBlue() * keep + b.getBlue() * amount));
    }

    // -------------------------------------------------------------------- icons
    /** Draws the UNO-Where app mark: a navy rounded square with an amber map pin. */
    public static void paintAppMark(Graphics2D g, int x, int y, int size) {
        smooth(g);
        g.setColor(NAVY);
        g.fillRoundRect(x, y, size, size, size / 3, size / 3);
        double cx = x + size / 2.0;
        double top = y + size * 0.20;
        double r = size * 0.22;
        Path2D pin = new Path2D.Double();
        pin.moveTo(cx, y + size * 0.82);
        pin.curveTo(cx - r * 1.6, top + r * 1.9, cx - r * 1.25, top, cx, top);
        pin.curveTo(cx + r * 1.25, top, cx + r * 1.6, top + r * 1.9, cx, y + size * 0.82);
        pin.closePath();
        g.setColor(AMBER);
        g.fill(pin);
        g.setColor(NAVY);
        double hole = r * 0.85;
        g.fill(new java.awt.geom.Ellipse2D.Double(cx - hole / 2, top + r * 0.75 - hole / 2, hole,hole));
    }

    /** A small component that shows the app mark at a fixed size. */
    public static JComponent appMark(int size) {
        JComponent mark = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                paintAppMark(g, 0, 0, size);
                g.dispose();
            }
        };
        Dimension d = new Dimension(size, size);
        mark.setPreferredSize(d);
        mark.setMinimumSize(d);
        mark.setMaximumSize(d);
        return mark;
    }

    /** Draws a simple line icon for the bottom navigation bar. */
    public static void paintNavIcon(Graphics2D g, String kind, int cx, int cy, Color color) {
        smooth(g);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case "explore": {
                g.drawOval(cx - 9, cy - 9, 18, 18);
                Path2D needle = new Path2D.Double();
                needle.moveTo(cx + 4, cy - 4);
                needle.lineTo(cx - 1.5, cy + 1.5);
                needle.lineTo(cx - 4, cy + 4);
                needle.lineTo(cx + 1.5, cy - 1.5);
                needle.closePath();
                g.fill(needle);
                break;
            }
            case "routes": {
                g.drawOval(cx - 8, cy + 3, 6, 6);
                g.drawOval(cx + 2, cy - 9, 6, 6);
                Path2D path = new Path2D.Double();
                path.moveTo(cx - 5, cy + 3);
                path.curveTo(cx - 5, cy - 4, cx + 5, cy + 4, cx + 5, cy - 3);
                g.draw(path);
                break;
            }
            case "directory": {
                g.drawOval(cx - 8, cy - 8, 12, 12);
                g.drawLine(cx + 2, cy + 2, cx + 8, cy + 8);
                break;
            }
            case "history": {
                g.drawOval(cx - 9, cy - 9, 18, 18);
                g.drawLine(cx, cy - 5, cx, cy);
                g.drawLine(cx, cy, cx + 4, cy + 3);
                break;
            }
            default:
                g.fillOval(cx - 3, cy - 3, 6, 6);
        }
    }

    /** Width in pixels of a string in the given font. */
    public static int textWidth(Graphics g, Font font, String text) {
        FontMetrics metrics = g.getFontMetrics(font);
        return metrics.stringWidth(text);
    }
}
