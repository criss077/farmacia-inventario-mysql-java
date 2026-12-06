package com.farmacia.vista;

import com.farmacia.modelo.ItemVenta;
import com.farmacia.modelo.Medicamento;
import com.farmacia.util.Ui;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

public class ItemVentaDialog extends JDialog {

    private final Map<Integer, Integer> enCarrito;
    private final JComboBox<Medicamento> cmbMedicamento;
    private final JSpinner spCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 1, 1));
    private final JLabel lblInfo = new JLabel(" ");
    private final JLabel lblError = new JLabel(" ");
    private ItemVenta resultado;

    public ItemVentaDialog(Window owner, List<Medicamento> disponibles, Map<Integer, Integer> enCarrito) {
        super(owner, "Agregar producto a la venta", ModalityType.APPLICATION_MODAL);
        this.enCarrito = enCarrito;
        cmbMedicamento = new JComboBox<>(disponibles.toArray(new Medicamento[0]));
        cmbMedicamento.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int i, boolean sel, boolean foco) {
                Medicamento m = (Medicamento) valor;
                String texto = m == null ? "" : m.getCodigo() + " - " + m.getNombreComercial();
                return super.getListCellRendererComponent(lista, texto, i, sel, foco);
            }
        });
        cmbMedicamento.addActionListener(e -> actualizarLimite());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        int fila = 0;
        fila = agregar(form, gc, fila, "Medicamento *", cmbMedicamento);
        fila = agregar(form, gc, fila, "", lblInfo);
        fila = agregar(form, gc, fila, "Cantidad *", spCantidad);
        lblError.setForeground(new Color(180, 0, 0));
        gc.gridx = 0;
        gc.gridy = fila;
        gc.gridwidth = 2;
        form.add(lblError, gc);

        JButton btnAceptar = new JButton("Agregar");
        btnAceptar.addActionListener(e -> aceptar());
        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.addActionListener(e -> dispose());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        botones.add(btnAceptar);
        botones.add(btnCancelar);
        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(btnAceptar);
        actualizarLimite();
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public ItemVenta getResultado() {
        return resultado;
    }

    private int maximo(Medicamento m) {
        return m.getStockTotal() - enCarrito.getOrDefault(m.getId(), 0);
    }

    private void actualizarLimite() {
        Medicamento m = (Medicamento) cmbMedicamento.getSelectedItem();
        if (m == null) {
            return;
        }
        int max = Math.max(maximo(m), 0);
        spCantidad.setModel(new SpinnerNumberModel(Math.min(1, Math.max(max, 1)), 1, Math.max(max, 1), 1));
        lblInfo.setText("Stock disponible: " + max + "   |   Precio: Bs " + Ui.dinero(m.getPrecioVenta())
                + (m.isRequiereReceta() ? "   |   REQUIERE RECETA" : ""));
        lblError.setText(max == 0 ? "Ya agregó todo el stock disponible de este medicamento" : " ");
    }

    private int agregar(JPanel panel, GridBagConstraints gc, int fila, String etiqueta, JComponent campo) {
        gc.gridx = 0;
        gc.gridy = fila;
        gc.gridwidth = 1;
        gc.weightx = 0;
        panel.add(new JLabel(etiqueta), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        panel.add(campo, gc);
        return fila + 1;
    }

    private void aceptar() {
        Medicamento m = (Medicamento) cmbMedicamento.getSelectedItem();
        if (m == null) {
            return;
        }
        try {
            spCantidad.commitEdit();
        } catch (java.text.ParseException e) {
            lblError.setText("La cantidad debe ser un número entero");
            return;
        }
        int cantidad = (Integer) spCantidad.getValue();
        if (maximo(m) <= 0 || cantidad > maximo(m)) {
            lblError.setText("La cantidad supera el stock disponible");
            return;
        }
        if (m.isRequiereReceta() && !Ui.confirmar(this,
                m.getNombreComercial() + " requiere receta médica.\n¿Se presentó y verificó la receta?")) {
            return;
        }
        resultado = new ItemVenta(m.getId(), m.getNombreComercial(), cantidad, m.getPrecioVenta());
        dispose();
    }
}
