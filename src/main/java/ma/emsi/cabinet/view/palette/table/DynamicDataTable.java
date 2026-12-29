package ma.emsi.cabinet.view.palette.table;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.theme.BordureArrondie;
import ma.emsi.cabinet.view.theme.Charte;

/** JTable réutilisable, dans un cadre arrondi, dont la hauteur des lignes suit l'espace visible. */
public class DynamicDataTable extends JPanel {
    private final JTable table;
    private final JScrollPane scrollPane;
    private int targetVisibleRows = 10;

    public DynamicDataTable(TableModel model) {
        super(new BorderLayout());
        table = new JTable(model);
        table.setFont(Theme.font(java.awt.Font.PLAIN, 14));
        table.setForeground(Theme.TEXT);
        table.setBackground(Theme.SURFACE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSelectionAllowed(true);
        table.setColumnSelectionAllowed(false);
        table.setFillsViewportHeight(true);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Charte.BORDURE);

        // Texte aligné à gauche, comme les en-têtes : plus facile à lire qu'un tableau centré.
        var aligned = new DefaultTableCellRenderer();
        aligned.setHorizontalAlignment(SwingConstants.LEADING);
        table.setDefaultRenderer(Object.class, aligned);
        table.setDefaultRenderer(Number.class, aligned);

        var header = table.getTableHeader();
        header.setFont(Theme.font(java.awt.Font.BOLD, 12));
        header.setForeground(Theme.TEXT_MUTED);
        header.setBackground(Charte.SURFACE_ALTERNEE);
        header.setPreferredSize(new Dimension(0, 42));
        ((DefaultTableCellRenderer) header.getDefaultRenderer())
                .setHorizontalAlignment(JLabel.LEADING);
        header.setReorderingAllowed(false);

        scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BordureArrondie.zone());
        scrollPane.getViewport().setBackground(Theme.SURFACE);
        add(scrollPane, BorderLayout.CENTER);
        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) { adjustRowHeight(); }
        });
        adjustRowHeight();
    }

    public JTable getTable() { return table; }
    public JScrollPane getScrollPane() { return scrollPane; }

    public void setTargetVisibleRows(int rows) {
        targetVisibleRows = Math.max(1, rows);
        adjustRowHeight();
    }

    public int selectedModelRow() {
        int selected = table.getSelectedRow();
        return selected < 0 ? -1 : table.convertRowIndexToModel(selected);
    }

    public void adjustRowHeight() {
        int available = scrollPane.getViewport().getExtentSize().height;
        int calculated = available <= 0 ? 44 : available / targetVisibleRows;
        table.setRowHeight(Math.max(38, Math.min(52, calculated)));
        float fontSize = 14F;
        table.setFont(Theme.font(java.awt.Font.PLAIN, fontSize));
    }
}
