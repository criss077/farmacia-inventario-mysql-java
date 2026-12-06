package com.farmacia.vista;

import com.farmacia.modelo.UsuarioFila;
import com.farmacia.util.Seguridad;

import javax.swing.*;
import java.awt.*;

public class UsuarioDialog extends JDialog {

    private final UsuarioFila original;
    private final JTextField txtUsername = new JTextField(18);
    private final JPasswordField txtPassword = new JPasswordField(18);
    private final JPasswordField txtConfirmar = new JPasswordField(18);
    private final JTextField txtCi = new JTextField(16);
    private final JTextField txtNombres = new JTextField(24);
    private final JTextField txtApellidos = new JTextField(24);
    private final JTextField txtTelefono = new JTextField(16);
    private final JTextField txtCorreo = new JTextField(24);
    private final JComboBox<String> cmbRol = new JComboBox<>(new String[]{"Administrador", "Farmacéutico", "Almacenero", "Auditor", "Contador", "Auxiliar contable"});
    private final JComboBox<com.farmacia.modelo.Contable.Sucursal> cmbSucursal = new JComboBox<>();
    private final JLabel lblError = new JLabel(" ");
    private UsuarioFila resultado;
    private String password;

    public UsuarioDialog(Window owner, UsuarioFila original) {
        super(owner, original == null ? "Nuevo usuario" : "Editar usuario", ModalityType.APPLICATION_MODAL);
        this.original = original;
        try {
            for (com.farmacia.modelo.Contable.Sucursal s : new com.farmacia.dao.ContabilidadDAO().sucursales(true)) {
                cmbSucursal.addItem(s);
            }
        } catch (Exception e) {
            cmbSucursal.addItem(new com.farmacia.modelo.Contable.Sucursal(1, "Casa Matriz", "", "", null, "", true, "ACTIVO"));
        }
        construir();
        if (original != null) {
            txtUsername.setText(original.username());
            txtCi.setText(original.ci());
            txtNombres.setText(original.nombres());
            txtApellidos.setText(original.apellidos());
            txtTelefono.setText(original.telefono() == null ? "" : original.telefono());
            txtCorreo.setText(original.correo() == null ? "" : original.correo());
            cmbRol.setSelectedIndex(original.idRol() - 1);
            for (int i = 0; i < cmbSucursal.getItemCount(); i++) {
                if (cmbSucursal.getItemAt(i).id() == original.idSucursal()) {
                    cmbSucursal.setSelectedIndex(i);
                }
            }
        }
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public UsuarioFila getResultado() {
        return resultado;
    }

    public String getPassword() {
        return password;
    }

    private void construir() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        int fila = 0;
        fila = agregar(form, gc, fila, "Usuario *", txtUsername);
        if (original == null) {
            fila = agregar(form, gc, fila, "Contraseña *", txtPassword);
            fila = agregar(form, gc, fila, "Confirmar contraseña *", txtConfirmar);
        }
        fila = agregar(form, gc, fila, "Rol *", cmbRol);
        fila = agregar(form, gc, fila, "Sucursal *", cmbSucursal);
        fila = agregar(form, gc, fila, "CI *", txtCi);
        fila = agregar(form, gc, fila, "Nombres *", txtNombres);
        fila = agregar(form, gc, fila, "Apellidos *", txtApellidos);
        fila = agregar(form, gc, fila, "Teléfono", txtTelefono);
        fila = agregar(form, gc, fila, "Correo", txtCorreo);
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
        String user = txtUsername.getText().trim();
        String ci = txtCi.getText().trim().toUpperCase();
        String nombres = txtNombres.getText().trim();
        String apellidos = txtApellidos.getText().trim();
        String telefono = txtTelefono.getText().trim();
        String correo = txtCorreo.getText().trim();
        if (!user.matches("[A-Za-z0-9._]{4,40}")) {
            error("Usuario: 4 a 40 caracteres (letras, números, punto o guion bajo)");
            return;
        }
        if (original == null) {
            String p = new String(txtPassword.getPassword());
            String msg = Seguridad.validarPolitica(p);
            if (msg != null) {
                error(msg);
                return;
            }
            if (!p.equals(new String(txtConfirmar.getPassword()))) {
                error("Las contraseñas no coinciden");
                return;
            }
            password = p;
        }
        if (!ci.matches("[0-9A-Z-]{5,20}")) {
            error("El CI debe tener de 5 a 20 caracteres");
            return;
        }
        if (nombres.length() < 2 || apellidos.length() < 2) {
            error("Nombres y apellidos son obligatorios");
            return;
        }
        if (!telefono.isEmpty() && !telefono.matches("[0-9+() -]{6,20}")) {
            error("Teléfono inválido");
            return;
        }
        if (!correo.isEmpty() && !correo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            error("El correo no tiene un formato válido");
            return;
        }
        int idRol = cmbRol.getSelectedIndex() + 1;
        resultado = new UsuarioFila(original == null ? 0 : original.idPersona(), user, ci, nombres, apellidos,
                telefono.isEmpty() ? null : telefono, correo.isEmpty() ? null : correo, idRol,
                (String) cmbRol.getSelectedItem(), original == null ? "ACTIVO" : original.estado(),
                ((com.farmacia.modelo.Contable.Sucursal) cmbSucursal.getSelectedItem()).id());
        dispose();
    }

    private void error(String mensaje) {
        lblError.setText(mensaje);
        pack();
    }
}
