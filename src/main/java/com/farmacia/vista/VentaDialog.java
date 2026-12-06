package com.farmacia.vista;

import com.farmacia.dao.ClienteDAO;
import com.farmacia.dao.MedicamentoDAO;
import com.farmacia.dao.VentaDAO;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.ItemVenta;
import com.farmacia.modelo.Medicamento;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VentaDialog extends JDialog {

    private final VentaDAO dao = new VentaDAO();
    private final Usuario usuario;
    private final List<Medicamento> disponibles = new ArrayList<>();
    private final JComboBox<ItemCatalogo> cmbCliente = new JComboBox<>();
    private final JComboBox<String> cmbMetodo = new JComboBox<>(new String[]{"EFECTIVO", "QR", "TARJETA", "TRANSFERENCIA"});
    private final List<ItemVenta> items = new ArrayList<>();
    private final DefaultTableModel modelo = Ui.modelo(
            new String[]{"Medicamento", "Cantidad", "Precio unit. (Bs)", "Subtotal (Bs)"},
            new Class<?>[]{String.class, Integer.class, Double.class, Double.class});
    private final JTable tabla = new JTable(modelo);
    private final JLabel lblTotal = new JLabel("Total: Bs 0.00");
    private int idRegistrada;

    public VentaDialog(Window owner, Usuario usuario) throws SQLException {
        super(owner, "Nueva venta", ModalityType.APPLICATION_MODAL);
        this.usuario = usuario;
        for (Medicamento m : new MedicamentoDAO().listar("", 0, "ACTIVO")) {
            if (m.getStockTotal() > 0) {
                disponibles.add(m);
            }
        }
        cmbCliente.addItem(new ItemCatalogo(0, "Cliente anónimo"));
        for (ItemCatalogo c : new ClienteDAO().activos()) {
            cmbCliente.addItem(c);
        }

        tabla.setRowHeight(24);
        tabla.getColumnModel().getColumn(2).setCellRenderer(Ui.montoRenderer());
        tabla.getColumnModel().getColumn(3).setCellRenderer(Ui.montoRenderer());
        Ui.anchos(tabla, 300, 80, 130, 130);

        JPanel cabecera = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        cabecera.add(new JLabel("Cliente:"));
        cabecera.add(cmbCliente);
        cabecera.add(new JLabel("   Método de pago:"));
        cabecera.add(cmbMetodo);
        cabecera.add(new JLabel("   Vendedor: " + usuario.getNombreCompleto()));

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

        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, 18f));
        JButton btnRegistrar = new JButton("Registrar venta");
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
        Map<Integer, Integer> carrito = new HashMap<>();
        for (ItemVenta it : items) {
            carrito.put(it.idMedicamento(), it.cantidad());
        }
        if (disponibles.isEmpty()) {
            Ui.aviso(this, "No hay medicamentos con stock disponible.");
            return;
        }
        ItemVentaDialog d = new ItemVentaDialog(this, disponibles, carrito);
        d.setVisible(true);
        ItemVenta nuevo = d.getResultado();
        if (nuevo == null) {
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).idMedicamento() == nuevo.idMedicamento()) {
                ItemVenta previo = items.get(i);
                items.set(i, new ItemVenta(previo.idMedicamento(), previo.medicamento(),
                        previo.cantidad() + nuevo.cantidad(), previo.precioUnitario()));
                refrescar();
                return;
            }
        }
        items.add(nuevo);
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
        for (ItemVenta it : items) {
            modelo.addRow(new Object[]{it.medicamento(), it.cantidad(), it.precioUnitario().doubleValue(),
                    it.subtotal().doubleValue()});
            total = total.add(it.subtotal());
        }
        lblTotal.setText("Total: Bs " + Ui.dinero(total));
    }

    private void registrar() {
        if (items.isEmpty()) {
            Ui.aviso(this, "Agregue al menos un producto a la venta.");
            return;
        }
        ItemCatalogo cliente = (ItemCatalogo) cmbCliente.getSelectedItem();
        Integer idCliente = cliente == null || cliente.getId() == 0 ? null : cliente.getId();
        try {
            idRegistrada = dao.registrar(usuario.getIdPersona(), idCliente,
                    (String) cmbMetodo.getSelectedItem(), new ArrayList<>(items));
            dispose();
        } catch (Exception e) {
            Ui.error(this, "No se pudo registrar la venta (no se guardó ningún cambio)", e);
        }
    }
}
