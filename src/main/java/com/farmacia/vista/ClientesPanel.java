package com.farmacia.vista;

import com.farmacia.dao.ClienteDAO;
import com.farmacia.dao.LogDAO;
import com.farmacia.modelo.ClienteInfo;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class ClientesPanel extends PanelCrud<ClienteInfo> {

    private static final String[] ETIQUETAS_ESTADO = {"Activos", "Inactivos", "Todos"};
    private static final String[] VALORES_ESTADO = {"ACTIVO", "INACTIVO", "TODOS"};
    private static final String[] ETIQUETAS_TIPO = {"Todos los tipos", "General", "Frecuente", "Institucional"};
    private static final String[] VALORES_TIPO = {"TODOS", "GENERAL", "FRECUENTE", "INSTITUCIONAL"};

    private final ClienteDAO dao = new ClienteDAO();
    private final LogDAO logDAO = new LogDAO();
    private final JTextField txtBuscar = new JTextField(22);
    private final JComboBox<String> cmbEstado = new JComboBox<>(ETIQUETAS_ESTADO);
    private final JComboBox<String> cmbTipo = new JComboBox<>(ETIQUETAS_TIPO);

    public ClientesPanel(Usuario usuario) {
        super(usuario, Permisos.CLIENTES);
        iniciar();
    }

    @Override
    protected String titulo() {
        return "Gestión de clientes";
    }

    @Override
    protected JPanel filtros() {
        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.addActionListener(e -> {
            txtBuscar.setText("");
            cmbEstado.setSelectedIndex(0);
            cmbTipo.setSelectedIndex(0);
            buscar();
        });
        txtBuscar.addActionListener(e -> buscar());
        cmbEstado.addActionListener(e -> buscar());
        cmbTipo.addActionListener(e -> buscar());
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.add(new JLabel("Buscar (CI o nombre):"));
        p.add(txtBuscar);
        p.add(new JLabel("Tipo:"));
        p.add(cmbTipo);
        p.add(new JLabel("Mostrar:"));
        p.add(cmbEstado);
        p.add(btnBuscar);
        p.add(btnLimpiar);
        return p;
    }

    @Override
    protected String[] columnas() {
        return new String[]{"ID", "CI", "Nombres", "Apellidos", "Teléfono", "Correo", "Tipo", "Estado"};
    }

    @Override
    protected Class<?>[] tipos() {
        return new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class,
                String.class, String.class, String.class};
    }

    @Override
    protected int[] anchos() {
        return new int[]{40, 100, 150, 170, 110, 220, 110, 80};
    }

    @Override
    protected List<ClienteInfo> consultar() throws Exception {
        return dao.listar(txtBuscar.getText(), VALORES_ESTADO[cmbEstado.getSelectedIndex()],
                VALORES_TIPO[cmbTipo.getSelectedIndex()]);
    }

    @Override
    protected Object[] fila(ClienteInfo c) {
        return new Object[]{c.id(), c.ci(), c.nombres(), c.apellidos(), c.telefono() == null ? "" : c.telefono(),
                c.correo() == null ? "" : c.correo(), c.tipo(), c.estado()};
    }

    @Override
    protected boolean inactivo(ClienteInfo c) {
        return "INACTIVO".equals(c.estado());
    }

    @Override
    protected void nuevo() {
        ClienteDialog d = new ClienteDialog(ventana(), null, dao);
        d.setVisible(true);
        ClienteInfo c = d.getResultado();
        if (c == null) {
            return;
        }
        try {
            dao.insertar(c);
            logDAO.registrar(usuario.getIdPersona(), "CREAR_CLIENTE", "cliente", "Cliente CI " + c.ci() + " creado");
            buscar();
            Ui.aviso(this, "Cliente registrado correctamente.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar el cliente", e);
        }
    }

    @Override
    protected void editar(ClienteInfo anterior) {
        ClienteDialog d = new ClienteDialog(ventana(), anterior, dao);
        d.setVisible(true);
        ClienteInfo c = d.getResultado();
        if (c == null) {
            return;
        }
        try {
            dao.actualizar(c);
            logDAO.registrar(usuario.getIdPersona(), "EDITAR_CLIENTE", "cliente", "Cliente CI " + c.ci() + " modificado");
            buscar();
            Ui.aviso(this, "Cliente actualizado correctamente.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar el cliente", e);
        }
    }

    @Override
    protected void cambiarEstado(ClienteInfo c) {
        boolean desactivar = !inactivo(c);
        if (!Ui.confirmar(this, (desactivar ? "¿Desactivar" : "¿Reactivar") + " al cliente \"" + c.nombreCompleto() + "\"?")) {
            return;
        }
        try {
            String nuevo = desactivar ? "INACTIVO" : "ACTIVO";
            dao.cambiarEstado(c.id(), nuevo);
            logDAO.registrar(usuario.getIdPersona(), desactivar ? "DESACTIVAR_CLIENTE" : "REACTIVAR_CLIENTE",
                    "cliente", "Cliente CI " + c.ci() + " pasó a " + nuevo);
            buscar();
        } catch (Exception e) {
            Ui.error(this, "No se pudo cambiar el estado", e);
        }
    }
}
