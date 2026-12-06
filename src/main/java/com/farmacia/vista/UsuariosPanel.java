package com.farmacia.vista;

import com.farmacia.dao.UsuarioDAO;
import com.farmacia.modelo.Usuario;
import com.farmacia.modelo.UsuarioFila;
import com.farmacia.util.Permisos;
import com.farmacia.util.Seguridad;
import com.farmacia.util.Ui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class UsuariosPanel extends PanelCrud<UsuarioFila> {

    private static final String[] ETIQUETAS_ESTADO = {"Activos", "Inactivos", "Todos"};
    private static final String[] VALORES_ESTADO = {"ACTIVO", "INACTIVO", "TODOS"};
    private static final String[] ROLES = {"Todos los roles", "Administrador", "Farmacéutico", "Almacenero", "Auditor", "Contador", "Auxiliar contable"};

    private final UsuarioDAO dao = new UsuarioDAO();
    private final JTextField txtBuscar = new JTextField(22);
    private final JComboBox<String> cmbRol = new JComboBox<>(ROLES);
    private final JComboBox<String> cmbEstado = new JComboBox<>(ETIQUETAS_ESTADO);
    private final JButton btnClave = new JButton("Restablecer contraseña");

    public UsuariosPanel(Usuario usuario) {
        super(usuario, Permisos.USUARIOS);
        btnClave.addActionListener(e -> restablecer());
        iniciar();
    }

    @Override
    protected String titulo() {
        return "Gestión de usuarios";
    }

    @Override
    protected JPanel filtros() {
        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.addActionListener(e -> {
            txtBuscar.setText("");
            cmbRol.setSelectedIndex(0);
            cmbEstado.setSelectedIndex(0);
            buscar();
        });
        txtBuscar.addActionListener(e -> buscar());
        cmbRol.addActionListener(e -> buscar());
        cmbEstado.addActionListener(e -> buscar());
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.add(new JLabel("Buscar (usuario, CI o nombre):"));
        p.add(txtBuscar);
        p.add(new JLabel("Rol:"));
        p.add(cmbRol);
        p.add(new JLabel("Mostrar:"));
        p.add(cmbEstado);
        p.add(btnBuscar);
        p.add(btnLimpiar);
        return p;
    }

    @Override
    protected List<JButton> extras() {
        return List.of(btnClave);
    }

    @Override
    protected String[] columnas() {
        return new String[]{"ID", "Usuario", "CI", "Nombres", "Apellidos", "Correo", "Rol", "Estado"};
    }

    @Override
    protected Class<?>[] tipos() {
        return new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class,
                String.class, String.class, String.class};
    }

    @Override
    protected int[] anchos() {
        return new int[]{40, 110, 100, 150, 170, 220, 110, 80};
    }

    @Override
    protected List<UsuarioFila> consultar() throws Exception {
        return dao.listar(txtBuscar.getText(), cmbRol.getSelectedIndex(), VALORES_ESTADO[cmbEstado.getSelectedIndex()]);
    }

    @Override
    protected Object[] fila(UsuarioFila u) {
        return new Object[]{u.idPersona(), u.username(), u.ci(), u.nombres(), u.apellidos(),
                u.correo() == null ? "" : u.correo(), u.rol(), u.estado()};
    }

    @Override
    protected boolean inactivo(UsuarioFila u) {
        return "INACTIVO".equals(u.estado());
    }

    @Override
    protected void nuevo() {
        UsuarioDialog d = new UsuarioDialog(ventana(), null);
        d.setVisible(true);
        if (d.getResultado() == null) {
            return;
        }
        try {
            dao.crear(d.getResultado(), d.getPassword(), usuario.getIdPersona());
            buscar();
            Ui.aviso(this, "Usuario creado correctamente.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar el usuario", e);
        }
    }

    @Override
    protected void editar(UsuarioFila u) {
        UsuarioDialog d = new UsuarioDialog(ventana(), u);
        d.setVisible(true);
        if (d.getResultado() == null) {
            return;
        }
        try {
            dao.actualizar(d.getResultado(), usuario.getIdPersona());
            buscar();
            Ui.aviso(this, "Usuario actualizado correctamente.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar el usuario", e);
        }
    }

    @Override
    protected void cambiarEstado(UsuarioFila u) {
        boolean desactivar = !inactivo(u);
        if (!Ui.confirmar(this, (desactivar ? "¿Desactivar" : "¿Reactivar") + " al usuario \"" + u.username() + "\"?")) {
            return;
        }
        try {
            dao.cambiarEstado(u, usuario.getIdPersona());
            buscar();
        } catch (Exception e) {
            Ui.error(this, "No se pudo cambiar el estado", e);
        }
    }

    private void restablecer() {
        UsuarioFila u = seleccionado();
        if (u == null) {
            return;
        }
        JPasswordField a = new JPasswordField(16);
        JPasswordField b = new JPasswordField(16);
        JPanel p = new JPanel(new GridLayout(4, 1, 4, 4));
        p.add(new JLabel("Nueva contraseña para " + u.username() + ":"));
        p.add(a);
        p.add(new JLabel("Confirmar contraseña:"));
        p.add(b);
        if (JOptionPane.showConfirmDialog(this, p, "Restablecer contraseña",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String clave = new String(a.getPassword());
        String msg = Seguridad.validarPolitica(clave);
        if (msg == null && !clave.equals(new String(b.getPassword()))) {
            msg = "Las contraseñas no coinciden.";
        }
        if (msg != null) {
            Ui.aviso(this, msg);
            return;
        }
        try {
            dao.restablecerPassword(u, clave, usuario.getIdPersona());
            Ui.aviso(this, "Contraseña restablecida.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo restablecer la contraseña", e);
        }
    }
}
