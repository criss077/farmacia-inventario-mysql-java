package com.farmacia.vista;

import com.farmacia.dao.CompraDAO;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.ItemCompra;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CompraDialog extends JDialog {

    private final CompraDAO dao = new CompraDAO();
    private final Usuario usuario;
    private final List<ItemCatalogo> medicamentos;
    private final JComboBox<ItemCatalogo> cmbProveedor;
    private final List<ItemCompra> items = new ArrayList<>();
    private final DefaultTableModel modelo = Ui.modelo(
            new String[]{"Medicamento", "Lote", "Vence", "Cantidad", "Precio unit. (Bs)", "Subtotal (Bs)"},
            new Class<?>[]{String.class, String.class, String.class, Integer.class, Double.class, Double.class});
    private final JTable tabla = new JTable(modelo);
    private final JLabel lblTotal = new JLabel("Total: Bs 0.00");
    private int idRegistrada;

    public CompraDialog(Window owner, Usuario usuario, List<ItemCatalogo> proveedores, List<ItemCatalogo> medicamentos) {
        super(owner, "Nueva compra", ModalityType.APPLICATION_MODAL);
        this.usuario = usuario;
        this.medicamentos = medicamentos;
        cmbProveedor = new JComboBox<>(proveedores.toArray(new ItemCatalogo[0]));

        tabla.setRowHeight(24);
        tabla.getColumnModel().getColumn(4).setCellRenderer(Ui.montoRenderer());
        tabla.getColumnModel().getColumn(5).setCellRenderer(Ui.montoRenderer());
        Ui.anchos(tabla, 230, 110, 90, 80, 120, 120);

        JPanel cabecera = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        cabecera.add(new JLabel("Proveedor *:"));
        cabecera.add(cmbProveedor);
        cabecera.add(new JLabel("      Registra: " + usuario.getNombreCompleto()));

        JButton btnAgregar = new JButton("Agregar producto");
        btnAgregar.addActionListener(e -> agregar());
        JButton btnQuitar = new JButton("Quitar");
        btnQuitar.addActionListener(e -> quitar());
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        acciones.add(btnAgregar);
        acciones.add(btnQuitar);

        JPanel centro = new JPanel(new BorderLayout(0, 4));
        centro.add(acciones, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(760, 240));
        centro.add(scroll, BorderLayout.CENTER);

        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, 16f));
        JButton btnRegistrar = new JButton("Registrar compra");
        btnRegistrar.addActionListener(e -> registrar());
        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.addActionListener(e -> dispose());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        botones.add(btnRegistrar);
        botones.add(btnCancelar);
        JPanel pie = new JPanel(new BorderLayout());
        pie.add(lblTotal, BorderLayout.WEST);
        pie.add(botones, BorderLayout.EAST);

        JPanel contenido = new JPanel(new BorderLayout(0, 6));
        contenido.setBorder(BorderFactory.createEmptyBorder(12, 14, 10, 14));
        contenido.add(cabecera, BorderLayout.NORTH);
        contenido.add(centro, BorderLayout.CENTER);
        contenido.add(pie, BorderLayout.SOUTH);
        setContentPane(contenido);
        pack();
        setLocationRelativeTo(owner);
    }

    public int getIdRegistrada() {
        return idRegistrada;
    }

    private void agregar() {
        ItemCompraDialog d = new ItemCompraDialog(this, medicamentos);
        d.setVisible(true);
        ItemCompra it = d.getResultado();
        if (it == null) {
            return;
        }
        for (ItemCompra existente : items) {
            if (existente.idMedicamento() == it.idMedicamento() && existente.nroLote().equals(it.nroLote())) {
                Ui.aviso(this, "El lote " + it.nroLote() + " de " + it.medicamento() + " ya está en la compra.");
                return;
            }
        }
        items.add(it);
        refrescar();
    }

    private void quitar() {
        int fila = tabla.getSelectedRow();
        if (fila >= 0) {
            items.remove(fila);
            refrescar();
        }
    }

    private void refrescar() {
        modelo.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        for (ItemCompra it : items) {
            modelo.addRow(new Object[]{it.medicamento(), it.nroLote(), it.vencimiento().format(Ui.FECHA),
                    it.cantidad(), it.precioUnitario().doubleValue(), it.subtotal().doubleValue()});
            total = total.add(it.subtotal());
        }
        lblTotal.setText("Total: Bs " + Ui.dinero(total));
    }

    private void registrar() {
        if (items.isEmpty()) {
            Ui.aviso(this, "Agregue al menos un producto a la compra.");
            return;
        }
        ItemCatalogo proveedor = (ItemCatalogo) cmbProveedor.getSelectedItem();
        if (proveedor == null) {
            Ui.aviso(this, "Seleccione un proveedor.");
            return;
        }
        if (!Ui.confirmar(this, "¿Registrar la compra a " + proveedor.getNombre() + "?\n" + lblTotal.getText())) {
            return;
        }
        try {
            idRegistrada = dao.registrar(proveedor.getId(), usuario.getIdPersona(), new ArrayList<>(items));
            Ui.aviso(this, "Compra #" + idRegistrada + " registrada. El stock de los lotes fue actualizado.");
            dispose();
        } catch (Exception e) {
            Ui.error(this, "No se pudo registrar la compra (no se guardó ningún cambio)", e);
        }
    }
}
