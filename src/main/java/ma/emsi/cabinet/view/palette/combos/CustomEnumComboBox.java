package ma.emsi.cabinet.view.palette.combos;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.model.enums.GroupeSanguin;
import ma.emsi.cabinet.model.enums.PrioriteAntecedent;
import ma.emsi.cabinet.model.enums.TypeAntecedent;

public class CustomEnumComboBox<E extends Enum<E>> extends JComboBox<CustomEnumComboBox.ComboItem<E>> {

    // Placeholder (1ère valeur)
    private String placeholder = "Sélectionner une valeur";

    // Style (proche de CustomTextField)
    private int arcWidth = 18;
    private int arcHeight = 18;

    private Color borderColor = Theme.BORDER;
    private Color backgroundColor = Theme.FIELD_BACKGROUND;

    private Color gainColor = Theme.TEXT;
    private Color lostColor = Theme.TEXT_MUTED;

    private Font gainFont = Theme.fieldFont();
    private Font lostFont = Theme.fieldFont();

    private Dimension preferred = new Dimension(360, Theme.FIELD_HEIGHT);

    // Format d’affichage (par défaut: NAME -> "Name" ou "SECRETAIRE" -> "Secretaire")
    private Function<E, String> labeler = CustomEnumComboBox::prettyEnum;

    public CustomEnumComboBox(Class<E> enumType) {
        this(enumType, null);
    }

    public CustomEnumComboBox(Class<E> enumType, String placeholder) {
        if (placeholder != null && !placeholder.isBlank()) this.placeholder = placeholder;

        setOpaque(false);
        setBorder(new EmptyBorder(5, 12, 5, 8));
        setPreferredSize(preferred);
        setMinimumSize(new Dimension(240, Theme.FIELD_HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.FIELD_HEIGHT));

        // UI minimal + custom renderer
        setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton(Theme.symbol(Theme.Symbol.CHEVRON_DOWN, 15, Theme.TEXT_MUTED));
                b.setBorderPainted(false);
                b.setFocusPainted(false);
                b.setContentAreaFilled(false);
                b.setOpaque(false);
                b.setPreferredSize(new Dimension(42, Theme.FIELD_HEIGHT - 2));
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                return b;
            }
        });

        // Remplir model : placeholder + valeurs enum
        DefaultComboBoxModel<ComboItem<E>> model = new DefaultComboBoxModel<>();
        model.addElement(ComboItem.placeholder(this.placeholder));

        Arrays.stream(enumType.getEnumConstants())
                .filter(Objects::nonNull)
                .forEach(v -> model.addElement(ComboItem.value(v, labeler.apply(v))));

        setModel(model);
        setSelectedIndex(0);

        // Renderer moderne + séparateur
        setRenderer(new ModernRenderer());
        setBackground(backgroundColor);
        setForeground(lostColor);

        // Style initial (lost)
        applyLostStyle();

        // Focus -> gain/lost
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { applyGainStyle(); }
            @Override public void focusLost(FocusEvent e)  { refreshStyleBasedOnSelection(); }
        });

        // Quand sélection change, ajuster style
        addActionListener(e -> refreshStyleBasedOnSelection());
    }

    // ===== Public API =====

    /** null si placeholder sélectionné */
    public E getSelectedEnum() {
        ComboItem<E> it = (ComboItem<E>) getSelectedItem();
        if (it == null || it.isPlaceholder()) return null;
        return it.getValue();
    }

    /** si value == null => placeholder */
    public void setSelectedEnum(E value) {
        ComboBoxModel<ComboItem<E>> m = getModel();
        if (value == null) {
            setSelectedIndex(0);
            refreshStyleBasedOnSelection();
            return;
        }
        for (int i = 0; i < m.getSize(); i++) {
            ComboItem<E> it = m.getElementAt(i);
            if (!it.isPlaceholder() && it.getValue() == value) {
                setSelectedIndex(i);
                refreshStyleBasedOnSelection();
                return;
            }
        }
        // si pas trouvé => placeholder
        setSelectedIndex(0);
        refreshStyleBasedOnSelection();
    }

    public void setPreferredFieldSize(int w, int h) {
        this.preferred = new Dimension(w, h);
        setPreferredSize(preferred);
        revalidate();
        repaint();
    }

    public void setArc(int arcW, int arcH) {
        this.arcWidth = arcW;
        this.arcHeight = arcH;
        repaint();
    }

    public void setLabeler(Function<E, String> labeler) {
        this.labeler = (labeler == null) ? CustomEnumComboBox::prettyEnum : labeler;
        // rebuild labels
        ComboBoxModel<ComboItem<E>> m = getModel();
        DefaultComboBoxModel<ComboItem<E>> nm = new DefaultComboBoxModel<>();
        nm.addElement(ComboItem.placeholder(this.placeholder));
        for (int i = 1; i < m.getSize(); i++) {
            ComboItem<E> it = m.getElementAt(i);
            nm.addElement(ComboItem.value(it.value, this.labeler.apply(it.value)));
        }
        setModel(nm);
        setSelectedIndex(0);
        refreshStyleBasedOnSelection();
    }

    // ===== Painting (fond arrondi + border) =====

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Background
        g2.setColor(backgroundColor);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), arcWidth, arcHeight);

        // Border
        g2.setColor(borderColor);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arcWidth, arcHeight);

        g2.dispose();
        super.paintComponent(g);
    }

    // ===== Style helpers =====

    private void refreshStyleBasedOnSelection() {
        if (getSelectedEnum() == null) applyLostStyle();
        else applyGainStyle();
    }

    private void applyLostStyle() {
        setFont(lostFont);
        setForeground(lostColor);
        repaint();
    }

    private void applyGainStyle() {
        setFont(gainFont);
        setForeground(gainColor);
        repaint();
    }

    // ===== Renderer moderne + séparateur =====

    private class ModernRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(
                JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus
        ) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            lbl.setBorder(new EmptyBorder(10, 12, 10, 12));
            lbl.setFont(Theme.font(Font.PLAIN, 15));
            lbl.setBackground(isSelected ? Theme.ACCENT_SOFT : Theme.SURFACE);
            lbl.setForeground(isSelected ? Theme.PRIMARY : Theme.TEXT);
            lbl.setOpaque(index >= 0);

            ComboItem<E> it = (ComboItem<E>) value;

            // Placeholder style
            if (it != null && it.isPlaceholder()) {
                lbl.setForeground(Theme.TEXT_MUTED);
            }

            // Petite séparation visuelle après placeholder (dans dropdown uniquement)
            if (index == 1) { // premier vrai élément => on ajoute un "separator line" via matte border
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                        new EmptyBorder(10, 12, 10, 12)
                ));
            }

            return lbl;
        }
    }

    // ===== Item wrapper =====

    // ---------------------------------------------------------------- accesseurs (générés par Lombok @Data dans DentalPro)
    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    public int getArcWidth() {
        return arcWidth;
    }

    public void setArcWidth(int arcWidth) {
        this.arcWidth = arcWidth;
    }

    public int getArcHeight() {
        return arcHeight;
    }

    public void setArcHeight(int arcHeight) {
        this.arcHeight = arcHeight;
    }

    public Color getBorderColor() {
        return borderColor;
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
    }

    public Color getBackgroundColor() {
        return backgroundColor;
    }

    public void setBackgroundColor(Color backgroundColor) {
        this.backgroundColor = backgroundColor;
    }

    public Color getGainColor() {
        return gainColor;
    }

    public void setGainColor(Color gainColor) {
        this.gainColor = gainColor;
    }

    public Color getLostColor() {
        return lostColor;
    }

    public void setLostColor(Color lostColor) {
        this.lostColor = lostColor;
    }

    public Font getGainFont() {
        return gainFont;
    }

    public void setGainFont(Font gainFont) {
        this.gainFont = gainFont;
    }

    public Font getLostFont() {
        return lostFont;
    }

    public void setLostFont(Font lostFont) {
        this.lostFont = lostFont;
    }

    public Dimension getPreferred() {
        return preferred;
    }

    public void setPreferred(Dimension preferred) {
        this.preferred = preferred;
    }

    public Function<E, String> getLabeler() {
        return labeler;
    }

    public static class ComboItem<T extends Enum<T>> {
        private final T value;
        private final String label;
        private final boolean placeholder;

        public ComboItem(T value, String label, boolean placeholder) {
            this.value = value;
            this.label = label;
            this.placeholder = placeholder;
        }

        public T getValue() { return value; }

        public String getLabel() { return label; }

        public static <T extends Enum<T>> ComboItem<T> placeholder(String label) {
            return new ComboItem<>(null, label, true);
        }

        public static <T extends Enum<T>> ComboItem<T> value(T value, String label) {
            return new ComboItem<>(value, label, false);
        }

        public boolean isPlaceholder() { return placeholder; }

        @Override public String toString() { return label; }
    }

    // ===== Pretty enum =====

    private static <E extends Enum<E>> String prettyEnum(E e) {
        if (e instanceof GroupeSanguin g) return g.libelle();
        if (e instanceof TypeAntecedent t) return t.libelle();
        if (e instanceof PrioriteAntecedent p) return p.libelle();
        // "SECRETAIRE" -> "Secretaire", "Homme" reste "Homme" si déjà bien
        String s = e.name().toLowerCase().replace('_', ' ');
        if (s.isBlank()) return e.name();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
