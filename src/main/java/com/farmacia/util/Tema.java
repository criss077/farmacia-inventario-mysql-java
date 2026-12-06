package com.farmacia.util;

import javax.swing.*;
import javax.swing.plaf.ColorUIResource;
import java.awt.*;
import java.net.URL;

public final class Tema {

    public static final Color MARINO = new Color(0x132B42);
    public static final Color MARINO_CLARO = new Color(0x24435F);
    public static final Color ACTIVO = new Color(0x245B8A);
    public static final Color ACENTO = new Color(0x1E6091);
    public static final Color FONDO = new Color(0xF3F6F9);
    public static final Color BORDE = new Color(0xE1E8EF);
    public static final Color TEXTO = new Color(0x10202F);
    public static final Color TEXTO_SUAVE = new Color(0x5A6B7B);
    public static final Color PELIGRO = new Color(0xC0392B);
    public static final Color ALERTA = new Color(0xB7791F);
    public static final Color OK = new Color(0x12805C);

    private Tema() {
    }

    public static void aplicar() {
        try {
            for (UIManager.LookAndFeelInfo i : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(i.getName())) {
                    UIManager.setLookAndFeel(i.getClassName());
                    break;
                }
            }
        } catch (Exception ignorada) {
        }
        UIManager.put("nimbusBase", new ColorUIResource(ACENTO));
        UIManager.put("nimbusBlueGrey", new ColorUIResource(new Color(0xA9B8C7)));
        UIManager.put("control", new ColorUIResource(FONDO));
        UIManager.put("nimbusSelectionBackground", new ColorUIResource(ACTIVO));
        UIManager.put("nimbusFocus", new ColorUIResource(new Color(0x2E86C1)));
        UIManager.put("text", new ColorUIResource(TEXTO));
        UIManager.put("ScrollBarUI", BarraUI.class.getName());
        UIManager.put("TableHeaderUI", CabeceraUI.class.getName());
        UIManager.put("Table.showGrid", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 0));
        UIManager.put("Table.alternateRowColor", new Color(0xF7FAFC));
        UIManager.put("Table.selectionBackground", new ColorUIResource(new Color(0xDCEAF6)));
        UIManager.put("Table.selectionForeground", new ColorUIResource(TEXTO));
        UIManager.put("Table[Enabled+Selected].textBackground", new ColorUIResource(new Color(0xDCEAF6)));
        UIManager.put("Table[Enabled+Selected].textForeground", new ColorUIResource(TEXTO));
        UIManager.put("Table[Disabled+Selected].textBackground", new ColorUIResource(new Color(0xDCEAF6)));
        UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder());
        UIManager.put("Table.cellNoFocusBorder", BorderFactory.createEmptyBorder(0, 6, 0, 6));
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDE));
        UIManager.put("defaultFont", new Font("SansSerif", Font.PLAIN, 13));
        UIManager.put("OptionPane.messageFont", new Font("SansSerif", Font.PLAIN, 13));
    }

    public static ImageIcon logo(int lado) {
        URL url = Tema.class.getResource("/img/logo.png");
        if (url == null) {
            return null;
        }
        Image img = new ImageIcon(url).getImage().getScaledInstance(lado, lado, Image.SCALE_SMOOTH);
        return new ImageIcon(img);
    }

    public static JButton primario(String texto) {
        JButton b = new JButton(texto);
        b.setBackground(ACENTO);
        b.setForeground(Color.WHITE);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 14f));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}
