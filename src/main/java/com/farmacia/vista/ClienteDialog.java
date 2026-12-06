package com.farmacia.vista;

import com.farmacia.dao.ClienteDAO;
import com.farmacia.modelo.ClienteInfo;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;

public class ClienteDialog extends JDialog {

    private final ClienteDAO dao;
    private final ClienteInfo original;
    private final JTextField txtCi = new JTextField(16);
    private final JTextField txtNombres = new JTextField(26);
    private final JTextField txtApellidos = new JTextField(26);
    private final JTextField txtTelefono = new JTextField(16);
    private final JTextField txtCorreo = new JTextField(26);
    private final JTextField txtDireccion = new JTextField(26);
    private final JComboBox<String> cmbTipo = new JComboBox<>(new String[]{"GENERAL", "FRECUENTE", "INSTITUCIONAL"});
    private final JLabel lblError = new JLabel(" ");
    private ClienteInfo resultado;

    public ClienteDialog(Window owner, ClienteInfo original, ClienteDAO dao) {
        super(owner, original == null ? "Nuevo cliente" : "Editar cliente", ModalityType.APPLICATION_MODAL);
        this.dao = dao;
        this.original = original;
        construir();
        if (original != null) {
            txtCi.setText(original.ci());
            cargar(original);
            cmbTipo.setSelectedItem(original.tipo());
        } else {
            txtCi.addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    buscarPersonaExistente();
                }
            });
        }
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public ClienteInfo getResultado() {
        return resultado;
    }

    private void cargar(ClienteInfo c) {
        txtNombres.setText(c.nombres());
        txtApellidos.setText(c.apellidos());
        txtTelefono.setText(c.telefono() == null ? "" : c.telefono());
        txtCorreo.setText(c.correo() == null ? "" : c.correo());
        txtDireccion.setText(c.direccion() == null ? "" : c.direccion());
    }

    private void buscarPersonaExistente() {
        String ci = txtCi.getText().trim();
        if (ci.isEmpty() || !txtNombres.getText().isBlank()) {
            return;
        }
        try {
            ClienteInfo p = dao.buscarPersonaPorCi(ci);
            if (p != null) {
                cargar(p);
                error("Esta persona ya existe en el sistema: se reutilizan sus datos");
            }
        } catch (SQLException ignorada) {
        }
    }

    private void construir() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        int fila = 0;
        fila = agregar(form, gc, fila, "CI / documento *", txtCi);
        fila = agregar(form, gc, fila, "Nombres *", txtNombres);
        fila = agregar(form, gc, fila, "Apellidos *", txtApellidos);
        fila = agregar(form, gc, fila, "Teléfono", txtTelefono);
        fila = agregar(form, gc, fila, "Correo", txtCorreo);
        fila = agregar(form, gc, fila, "Dirección", txtDireccion);
        fila = agregar(form, gc, fila, "Tipo de cliente *", cmbTipo);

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

    private void guardar() {
        String ci = txtCi.getText().trim().toUpperCase();
        String nombres = txtNombres.getText().trim();
        String apellidos = txtApellidos.getText().trim();
        String telefono = txtTelefono.getText().trim();
        String correo = txtCorreo.getText().trim();
        String direccion = txtDireccion.getText().trim();

        if (!ci.matches("[0-9A-Z-]{5,20}")) {
            error("El CI debe tener de 5 a 20 caracteres (números, letras o guion)");
            return;
        }
        if (nombres.length() < 2 || nombres.length() > 80) {
            error("Los nombres son obligatorios (2 a 80 caracteres)");
            return;
        }
        if (apellidos.length() < 2 || apellidos.length() > 80) {
            error("Los apellidos son obligatorios (2 a 80 caracteres)");
            return;
        }
        if (!telefono.isEmpty() && !telefono.matches("[0-9+() -]{6,20}")) {
            error("Teléfono inválido (6 a 20 caracteres: números, +, -, paréntesis)");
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
        resultado = new ClienteInfo(original == null ? 0 : original.id(), ci, nombres, apellidos,
                telefono.isEmpty() ? null : telefono, correo.isEmpty() ? null : correo,
                direccion.isEmpty() ? null : direccion, (String) cmbTipo.getSelectedItem(),
                original == null ? "ACTIVO" : original.estado());
        dispose();
    }

    private void error(String mensaje) {
        lblError.setText(mensaje);
        pack();
    }
}
