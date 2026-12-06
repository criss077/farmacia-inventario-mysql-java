package com.farmacia.util;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public final class Ui {

    public static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Ui() {
    }

    public static void error(Component padre, String mensaje, Exception e) {
        String texto = e instanceof NegocioException ? e.getMessage() : mensaje + ":\n" + e.getMessage();
        JOptionPane.showMessageDialog(padre, texto, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void aviso(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Información", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirmar(Component padre, String pregunta) {
        return JOptionPane.showConfirmDialog(padre, pregunta, "Confirmar",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static boolean pedir(Component padre, String titulo, String[] etiquetas, JComponent[] campos) {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < etiquetas.length; i++) {
            gc.gridx = 0;
            gc.gridy = i;
            gc.weightx = 0;
            p.add(new JLabel(etiquetas[i]), gc);
            gc.gridx = 1;
            gc.weightx = 1;
            p.add(campos[i], gc);
        }
        return JOptionPane.showConfirmDialog(padre, p, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    public static BigDecimal monto(String texto) {
        return new BigDecimal(texto.trim().replace(',', '.'));
    }

    public static LocalDate fecha(String texto) throws DateTimeParseException {
        return LocalDate.parse(texto.trim(), FECHA);
    }

    public static String dinero(BigDecimal valor) {
        return valor == null ? "" : String.format(Locale.US, "%.2f", valor);
    }

    public static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 18f));
        return l;
    }

    public static DefaultTableModel modelo(String[] columnas, Class<?>[] tipos) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columna) {
                return tipos[columna];
            }
        };
    }

    public static DefaultTableCellRenderer montoRenderer() {
        return new DefaultTableCellRenderer() {
            {
                setHorizontalAlignment(SwingConstants.RIGHT);
            }

            @Override
            protected void setValue(Object valor) {
                setText(valor == null ? "" : String.format(Locale.US, "%.2f", ((Number) valor).doubleValue()));
            }
        };
    }

    public static void anchos(JTable tabla, int... anchos) {
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
    }
}
