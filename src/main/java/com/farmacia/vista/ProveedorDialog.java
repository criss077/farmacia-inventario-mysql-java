package com.farmacia.vista;

import com.farmacia.dao.ProveedorDAO;
import com.farmacia.modelo.Proveedor;
import com.farmacia.util.Ui;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProveedorDialog extends JDialog {

    private final ProveedorDAO dao;
    private final Proveedor original;
    private final JTextField txtRazon = new JTextField(30);
    private final JTextField txtCorreo = new JTextField(30);
    private final JTextField txtDireccion = new JTextField(30);
    private final JTextField txtTelefono = new JTextField(14);
    private final DefaultListModel<String> telefonos = new DefaultListModel<>();
    private final JList<String> listaTelefonos = new JList<>(telefonos);
    private final JLabel lblError = new JLabel(" ");
    private Proveedor resultado;

    public ProveedorDialog(Window owner, Proveedor original, ProveedorDAO dao) {
        super(owner, original == null ? "Nuevo proveedor" : "Editar proveedor", ModalityType.APPLICATION_MODAL);
        this.dao = dao;
        this.original = original;
        construir();
        if (original != null) {
            txtRazon.setText(original.razonSocial());
            txtCorreo.setText(original.correo() == null ? "" : original.correo());
            txtDireccion.setText(original.direccion() == null ? "" : original.direccion());
            original.telefonos().forEach(telefonos::addElement);
        }
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public Proveedor getResultado() {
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
        fila = agregar(form, gc, fila, "Razón social *", txtRazon);
        fila = agregar(form, gc, fila, "Correo", txtCorreo);
        fila = agregar(form, gc, fila, "Dirección", txtDireccion);

        JButton btnAgregar = new JButton("Agregar");
        btnAgregar.addActionListener(e -> agregarTelefono());
        txtTelefono.addActionListener(e -> agregarTelefono());
        JButton btnQuitar = new JButton("Quitar");
        btnQuitar.addActionListener(e -> {
            int i = listaTelefonos.getSelectedIndex();
            if (i >= 0) {
                telefonos.remove(i);
            }
        });
        JPanel entrada = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        entrada.add(txtTelefono);
        entrada.add(btnAgregar);
        entrada.add(btnQuitar);

        JScrollPane scroll = new JScrollPane(listaTelefonos);
        scroll.setPreferredSize(new Dimension(200, 80));
        JPanel panelTel = new JPanel(new BorderLayout(0, 4));
        panelTel.add(entrada, BorderLayout.NORTH);
        panelTel.add(scroll, BorderLayout.CENTER);
        fila = agregar(form, gc, fila, "Teléfonos *", panelTel);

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

    private void agregarTelefono() {
        String t = txtTelefono.getText().trim();
        if (!t.matches("[0-9+() -]{6,20}")) {
            error("Teléfono inválido (6 a 20 caracteres: números, +, -, paréntesis)");
            return;
        }
        if (telefonos.contains(t)) {
            error("Ese teléfono ya está en la lista");
            return;
        }
        telefonos.addElement(t);
        txtTelefono.setText("");
        error(" ");
    }

    private void guardar() {
        String razon = txtRazon.getText().trim();
        String correo = txtCorreo.getText().trim();
        String direccion = txtDireccion.getText().trim();

        if (razon.length() < 3 || razon.length() > 100) {
            error("La razón social es obligatoria (3 a 100 caracteres)");
            return;
        }
        if (!correo.isEmpty() && (correo.length() > 100 || !correo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))) {
            error("El correo no tiene un formato válido");
            return;
        }
        if (direccion.length() > 150) {
            error("La dirección admite máximo 150 caracteres");
            return;
        }
        if (telefonos.isEmpty()) {
            error("Registre al menos un teléfono de contacto");
            return;
        }
        try {
            if (dao.existeRazon(razon, original == null ? 0 : original.id())) {
                error("Ya existe un proveedor con esa razón social");
                return;
            }
        } catch (SQLException e) {
            error("No se pudo validar la razón social: " + e.getMessage());
            return;
        }
        List<String> tels = new ArrayList<>();
        for (int i = 0; i < telefonos.size(); i++) {
            tels.add(telefonos.get(i));
        }
        resultado = new Proveedor(original == null ? 0 : original.id(), razon,
                correo.isEmpty() ? null : correo, direccion.isEmpty() ? null : direccion,
                original == null ? "ACTIVO" : original.estado(), tels);
        dispose();
    }

    private void error(String mensaje) {
        lblError.setText(mensaje);
        pack();
    }
}
