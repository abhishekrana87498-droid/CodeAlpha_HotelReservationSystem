package com.codealpha.hotel.view.common;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

public class StyledTable extends JTable {

    private int hoveredRow = -1;
    private Color hoverColor = new Color(0xF8FAFC);

    public StyledTable(TableModel model) {
        super(model);
        configure();
    }

    public StyledTable() {
        super();
        configure();
    }

    private void configure() {
        setRowHeight(38);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setGridColor(new Color(0xE2E8F0));
        setIntercellSpacing(new Dimension(0, 1));
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setAutoCreateRowSorter(true);
        setFillsViewportHeight(true);
        setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        setSelectionBackground(new Color(0xE0F2FE));
        setSelectionForeground(new Color(0x0F172A));

        JTableHeader header = getTableHeader();
        header.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        header.setBackground(new Color(0xF8FAFC));
        header.setForeground(new Color(0x334155));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xCBD5E1)));
        header.setReorderingAllowed(false);

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                if (row != hoveredRow) {
                    hoveredRow = row;
                    repaint();
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredRow != -1) {
                    hoveredRow = -1;
                    repaint();
                }
            }
        });
    }

    public void setHoverColor(Color hoverColor) {
        this.hoverColor = hoverColor;
    }

    @Override
    public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
        Component c = super.prepareRenderer(renderer, row, column);
        if (!isRowSelected(row)) {
            if (row == hoveredRow) {
                c.setBackground(hoverColor);
            } else {
                c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xFCFDFE));
            }
        }
        return c;
    }
}