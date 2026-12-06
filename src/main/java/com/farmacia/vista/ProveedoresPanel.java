package com.farmacia.vista;

import com.farmacia.dao.LogDAO;
import com.farmacia.dao.ProveedorDAO;
import com.farmacia.modelo.Proveedor;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class ProveedoresPanel extends PanelCrud<Proveedor> {

    private static final String[] ETIQUETAS = {"Activos", "Inactivos", "Todos"};
    private static final String[] VALORES = {"ACTIVO", "INACTIVO", "TODOS"};

    private final ProveedorDAO dao = new ProveedorDAO();
    private final LogDAO logDAO = new LogDAO();
    private final JTextField txtBuscar = new JTextField(24);
    private final JComboBox<String> cmbEstado = new JComboBox<>(ETIQUETAS);

    public ProveedoresPanel(Usuario usuario) {
        super(usuario, Permisos.PROVEEDORES);
        iniciar();
    }

    @Override
    protected String titulo() {
        return "Gestión de proveedores";
    }

    @Override
    protected JPanel filtros() {
        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.addActionListener(e -> {
            txtBuscar.setText("");
            cmbEstado.setSelectedIndex(0);
            buscar();
        });
        txtBuscar.addActionListener(e -> buscar());
        cmbEstado.addActionListener(e -> buscar());
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.add(new JLabel("Buscar:"));
        p.add(txtBuscar);
        p.add(new JLabel("Mostrar:"));
        p.add(cmbEstado);
        p.add(btnBuscar);
        p.add(btnLimpiar);
        return p;
    }

    @Override
    protected String[] columnas() {
        return new String[]{"ID", "Razón social", "Correo", "Dirección", "Teléfonos", "Estado"};
    }

    @Override
    protected Class<?>[] tipos() {
        return new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class, String.class};
    }

    @Override
    protected int[] anchos() {
        return new int[]{40, 260, 200, 220, 200, 80};
    }

    @Override
    protected List<Proveedor> consultar() throws Exception {
        return dao.listar(txtBuscar.getText(), VALORES[cmbEstado.getSelectedIndex()]);
    }

    @Override
    protected Object[] fila(Proveedor p) {
        return new Object[]{p.id(), p.razonSocial(), p.correo() == null ? "" : p.correo(),
                p.direccion() == null ? "" : p.direccion(), String.join(", ", p.telefonos()), p.estado()};
    }

    @Override
    protected boolean inactivo(Proveedor p) {
        return "INACTIVO".equals(p.estado());
    }

    @Override
    protected void nuevo() {
        ProveedorDialog d = new ProveedorDialog(ventana(), null, dao);
        d.setVisible(true);
        Proveedor p = d.getResultado();
        if (p == null) {
            return;
        }
        try {
            dao.insertar(p);
            logDAO.registrar(usuario.getIdPersona(), "CREAR_PROVEEDOR", "proveedor",
                    "Proveedor " + p.razonSocial() + " creado");
            buscar();
            Ui.aviso(this, "Proveedor registrado correctamente.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar el proveedor", e);
        }
    }

    @Override
    protected void editar(Proveedor anterior) {
        ProveedorDialog d = new ProveedorDialog(ventana(), anterior, dao);
        d.setVisible(true);
        Proveedor p = d.getResultado();
        if (p == null) {
            return;
        }
        try {
            dao.actualizar(p);
            logDAO.registrar(usuario.getIdPersona(), "EDITAR_PROVEEDOR", "proveedor",
                    "Proveedor " + p.razonSocial() + " modificado");
            buscar();
            Ui.aviso(this, "Proveedor actualizado correctamente.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar el proveedor", e);
        }
    }

    @Override
    protected void cambiarEstado(Proveedor p) {
        boolean desactivar = !inactivo(p);
        if (!Ui.confirmar(this, (desactivar ? "¿Desactivar" : "¿Reactivar") + " al proveedor \"" + p.razonSocial() + "\"?")) {
            return;
        }
        try {
            String nuevo = desactivar ? "INACTIVO" : "ACTIVO";
            dao.cambiarEstado(p.id(), nuevo);
            logDAO.registrar(usuario.getIdPersona(), desactivar ? "DESACTIVAR_PROVEEDOR" : "REACTIVAR_PROVEEDOR",
                    "proveedor", "Proveedor " + p.razonSocial() + " pasó a " + nuevo);
            buscar();
        } catch (Exception e) {
            Ui.error(this, "No se pudo cambiar el estado", e);
        }
    }
}
