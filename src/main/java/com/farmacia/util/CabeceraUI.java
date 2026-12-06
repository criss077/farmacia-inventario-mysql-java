package com.farmacia.util;

import javax.swing.*;
import javax.swing.plaf.basic.BasicTableHeaderUI;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

public class CabeceraUI extends BasicTableHeaderUI {

    public static javax.swing.plaf.ComponentUI createUI(JComponent c) {
        return new CabeceraUI();
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int col) {
                super.getTableCellRendererComponent(t, v, false, false, r, col);
                setBackground(new Color(0xEEF3F8));
                setForeground(Tema.TEXTO_SUAVE);
                setFont(getFont().deriveFont(Font.BOLD, 12f));
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.BORDE),
                        BorderFactory.createEmptyBorder(0, 8, 0, 8)));
                setPreferredSize(new Dimension(getPreferredSize().width, 32));
                setHorizontalAlignment(v instanceof Number ? RIGHT : LEFT);
                return this;
            }
        });
    }
}
