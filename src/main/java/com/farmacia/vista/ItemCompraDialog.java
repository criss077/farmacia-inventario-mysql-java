package com.farmacia.vista;

import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.ItemCompra;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.farmacia.util.Ui;

public class ItemCompraDialog extends JDialog {

    private final JComboBox<ItemCatalogo> cmbMedicamento;
    private final JTextField txtLote = new JTextField(16);
    private final JTextField txtVence = new JTextField(10);
    private final JSpinner spCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
    private final JTextField txtPrecio = new JTextField(10);
    private final JLabel lblError = new JLabel(" ");
    private ItemCompra resultado;

    public ItemCompraDialog(Window owner, List<ItemCatalogo> medicamentos) {
        super(owner, "Agregar producto a la compra", ModalityType.APPLICATION_MODAL);
        cmbMedicamento = new JComboBox<>(medicamentos.toArray(new ItemCatalogo[0]));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        int fila = 0;
        fila = agregar(form, gc, fila, "Medicamento *", cmbMedicamento);
        fila = agregar(form, gc, fila, "Nro. de lote *", txtLote);
        fila = agregar(form, gc, fila, "Vencimiento (dd/mm/aaaa) *", txtVence);
        fila = agregar(form, gc, fila, "Cantidad *", spCantidad);
        fila = agregar(form, gc, fila, "Precio unitario de compra (Bs) *", txtPrecio);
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
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public ItemCompra getResultado() {
        return resultado;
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
        String lote = txtLote.getText().trim().toUpperCase();
        if (!lote.matches("[A-Z0-9-]{2,30}")) {
            error("El lote debe tener de 2 a 30 caracteres (letras, números o guion)");
            return;
        }
        LocalDate vence;
        try {
            vence = Ui.fecha(txtVence.getText());
        } catch (DateTimeParseException e) {
            error("La fecha de vencimiento debe tener el formato dd/mm/aaaa");
            return;
        }
        if (!vence.isAfter(LocalDate.now())) {
            error("El lote ya está vencido o vence hoy: no se puede ingresar");
            return;
        }
        BigDecimal precio;
        try {
            precio = new BigDecimal(txtPrecio.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            error("El precio debe ser un número válido");
            return;
        }
        if (precio.signum() < 0 || precio.scale() > 2 || precio.compareTo(new BigDecimal("99999999.99")) > 0) {
            error("El precio debe ser positivo, con máximo 2 decimales");
            return;
        }
        try {
            spCantidad.commitEdit();
        } catch (java.text.ParseException e) {
            error("La cantidad debe ser un número entero");
            return;
        }
        ItemCatalogo med = (ItemCatalogo) cmbMedicamento.getSelectedItem();
        resultado = new ItemCompra(med.getId(), med.getNombre(), lote, vence, (Integer) spCantidad.getValue(), precio);
        dispose();
    }

    private void error(String mensaje) {
        lblError.setText(mensaje);
        pack();
    }
}
