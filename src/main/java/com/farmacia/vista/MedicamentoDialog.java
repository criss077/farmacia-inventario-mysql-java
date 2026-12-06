package com.farmacia.vista;

import com.farmacia.dao.MedicamentoDAO;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.Medicamento;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.ParseException;
import java.util.List;

public class MedicamentoDialog extends JDialog {

    private final MedicamentoDAO dao;
    private final Medicamento original;
    private final JTextField txtCodigo = new JTextField(14);
    private final JTextField txtNombre = new JTextField(28);
    private final JTextField txtPrincipio = new JTextField(28);
    private final JTextField txtPresentacion = new JTextField(28);
    private final JTextField txtPrecio = new JTextField(10);
    private final JSpinner spStockMinimo = new JSpinner(new SpinnerNumberModel(10, 0, 100000, 1));
    private final JCheckBox chkReceta = new JCheckBox("Requiere receta médica");
    private final JComboBox<ItemCatalogo> cmbCategoria;
    private final JComboBox<ItemCatalogo> cmbLaboratorio;
    private final JLabel lblError = new JLabel(" ");
    private Medicamento resultado;

    public MedicamentoDialog(Window owner, Medicamento original, List<ItemCatalogo> categorias,
                             List<ItemCatalogo> laboratorios, MedicamentoDAO dao) {
        super(owner, original == null ? "Nuevo medicamento" : "Editar medicamento",
                ModalityType.APPLICATION_MODAL);
        this.dao = dao;
        this.original = original;
        cmbCategoria = new JComboBox<>(categorias.toArray(new ItemCatalogo[0]));
        cmbLaboratorio = new JComboBox<>(laboratorios.toArray(new ItemCatalogo[0]));
        construir();
        if (original != null) {
            cargar(original);
        }
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public Medicamento getResultado() {
        return resultado;
    }

    private void construir() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        int fila = 0;
        fila = agregar(form, gc, fila, "Código *", txtCodigo);
        fila = agregar(form, gc, fila, "Nombre comercial *", txtNombre);
        fila = agregar(form, gc, fila, "Principio activo *", txtPrincipio);
        fila = agregar(form, gc, fila, "Presentación *", txtPresentacion);
        fila = agregar(form, gc, fila, "Precio de venta (Bs) *", txtPrecio);
        fila = agregar(form, gc, fila, "Stock mínimo *", spStockMinimo);
        fila = agregar(form, gc, fila, "Categoría *", cmbCategoria);
        fila = agregar(form, gc, fila, "Laboratorio *", cmbLaboratorio);
        fila = agregar(form, gc, fila, "", chkReceta);

        lblError.setForeground(new Color(180, 0, 0));
        gc.gridx = 0;
        gc.gridy = fila;
        gc.gridwidth = 2;
        form.add(lblError, gc);

        JButton btnGuardar = new JButton("Guardar");
        btnGuardar.addActionListener(e -> guardar());
        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.addActionListener(e -> dispose());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        botones.add(btnGuardar);
        botones.add(btnCancelar);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(btnGuardar);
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

    private void cargar(Medicamento m) {
        txtCodigo.setText(m.getCodigo());
        txtNombre.setText(m.getNombreComercial());
        txtPrincipio.setText(m.getPrincipioActivo());
        txtPresentacion.setText(m.getPresentacion());
        txtPrecio.setText(m.getPrecioVenta().toPlainString());
        spStockMinimo.setValue(m.getStockMinimo());
        chkReceta.setSelected(m.isRequiereReceta());
        seleccionar(cmbCategoria, m.getIdCategoria());
        seleccionar(cmbLaboratorio, m.getIdLaboratorio());
    }

    private void seleccionar(JComboBox<ItemCatalogo> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void guardar() {
        String codigo = txtCodigo.getText().trim().toUpperCase();
        String nombre = txtNombre.getText().trim();
        String principio = txtPrincipio.getText().trim();
        String presentacion = txtPresentacion.getText().trim();

        if (!codigo.matches("[A-Z0-9-]{3,20}")) {
            error("El código debe tener de 3 a 20 caracteres (letras, números o guion)");
            return;
        }
        if (nombre.isEmpty() || nombre.length() > 100) {
            error("El nombre comercial es obligatorio (máximo 100 caracteres)");
            return;
        }
        if (principio.isEmpty() || principio.length() > 100) {
            error("El principio activo es obligatorio (máximo 100 caracteres)");
            return;
        }
        if (presentacion.isEmpty() || presentacion.length() > 60) {
            error("La presentación es obligatoria (máximo 60 caracteres)");
            return;
        }

        BigDecimal precio;
        try {
            precio = new BigDecimal(txtPrecio.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            error("El precio debe ser un número válido");
            return;
        }
        if (precio.compareTo(BigDecimal.ZERO) <= 0) {
            error("El precio debe ser mayor a cero");
            return;
        }
        if (precio.scale() > 2) {
            error("El precio admite como máximo 2 decimales");
            return;
        }
        if (precio.compareTo(new BigDecimal("99999999.99")) > 0) {
            error("El precio es demasiado grande");
            return;
        }

        try {
            spStockMinimo.commitEdit();
        } catch (ParseException e) {
            error("El stock mínimo debe ser un número entero");
            return;
        }
        int stockMinimo = (Integer) spStockMinimo.getValue();

        try {
            if (dao.existeCodigo(codigo, original == null ? 0 : original.getId())) {
                error("Ya existe un medicamento con el código " + codigo);
                return;
            }
        } catch (SQLException e) {
            error("No se pudo validar el código: " + e.getMessage());
            return;
        }

        ItemCatalogo categoria = (ItemCatalogo) cmbCategoria.getSelectedItem();
        ItemCatalogo laboratorio = (ItemCatalogo) cmbLaboratorio.getSelectedItem();

        Medicamento m = new Medicamento();
        m.setId(original == null ? 0 : original.getId());
        m.setCodigo(codigo);
        m.setNombreComercial(nombre);
        m.setPrincipioActivo(principio);
        m.setPresentacion(presentacion);
        m.setPrecioVenta(precio);
        m.setStockMinimo(stockMinimo);
        m.setRequiereReceta(chkReceta.isSelected());
        m.setEstado(original == null ? "ACTIVO" : original.getEstado());
        m.setIdCategoria(categoria.getId());
        m.setCategoria(categoria.getNombre());
        m.setIdLaboratorio(laboratorio.getId());
        m.setLaboratorio(laboratorio.getNombre());
        resultado = m;
        dispose();
    }

    private void error(String mensaje) {
        lblError.setText(mensaje);
        pack();
    }
}
