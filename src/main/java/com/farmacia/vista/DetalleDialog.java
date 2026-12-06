package com.farmacia.vista;

import com.farmacia.modelo.DetalleLinea;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

public class DetalleDialog extends JDialog {

    public DetalleDialog(Window owner, String titulo, String resumen, List<DetalleLinea> lineas) {
        super(owner, titulo, ModalityType.APPLICATION_MODAL);
        DefaultTableModel modelo = Ui.modelo(
                new String[]{"Medicamento", "Lote", "Cantidad", "Precio unit. (Bs)", "Subtotal (Bs)"},
                new Class<?>[]{String.class, String.class, Integer.class, Double.class, Double.class});
        BigDecimal total = BigDecimal.ZERO;
        for (DetalleLinea l : lineas) {
            modelo.addRow(new Object[]{l.medicamento(), l.lote(), l.cantidad(),
                    l.precio().doubleValue(), l.subtotal().doubleValue()});
            total = total.add(l.subtotal());
        }
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(24);
        tabla.getColumnModel().getColumn(3).setCellRenderer(Ui.montoRenderer());
        tabla.getColumnModel().getColumn(4).setCellRenderer(Ui.montoRenderer());
        Ui.anchos(tabla, 240, 110, 80, 120, 120);

        JLabel lblResumen = new JLabel(resumen);
        lblResumen.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        JLabel lblTotal = new JLabel("Total: Bs " + Ui.dinero(total));
        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, 16f));
        JButton cerrar = new JButton("Cerrar");
        cerrar.addActionListener(e -> dispose());
        JPanel pie = new JPanel(new BorderLayout());
        pie.add(lblTotal, BorderLayout.WEST);
        pie.add(cerrar, BorderLayout.EAST);
        pie.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        contenido.add(lblResumen, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(700, 220));
        contenido.add(scroll, BorderLayout.CENTER);
        contenido.add(pie, BorderLayout.SOUTH);
        setContentPane(contenido);
        getRootPane().setDefaultButton(cerrar);
        pack();
        setLocationRelativeTo(owner);
    }
}
