package com.farmacia.vista;

import com.farmacia.dao.ContabilidadDAO;
import com.farmacia.modelo.Contable.Cuenta;
import com.farmacia.modelo.Contable.Sucursal;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class PlanCuentasPanel extends PanelCrud<Cuenta> {

    private static final String[] TIPOS = {"TODOS", "ACTIVO", "PASIVO", "CAPITAL", "INGRESOS", "EGRESOS", "ORDEN"};
    private final ContabilidadDAO dao = new ContabilidadDAO();
    private final JTextField txtBuscar = new JTextField(20);
    private final JComboBox<String> cmbTipo = new JComboBox<>(TIPOS);
    private final JComboBox<String> cmbEstado = new JComboBox<>(new String[]{"Activas", "Inactivas", "Todas"});

    public PlanCuentasPanel(Usuario usuario) {
        super(usuario, Permisos.PLAN_CUENTAS);
        iniciar();
    }

    @Override
    protected String titulo() {
        return "Plan de cuentas";
    }

    @Override
    protected JPanel filtros() {
        JButton buscar = new JButton("Buscar");
        buscar.addActionListener(e -> buscar());
        txtBuscar.addActionListener(e -> buscar());
        cmbTipo.addActionListener(e -> buscar());
        cmbEstado.addActionListener(e -> buscar());
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.add(new JLabel("Buscar:"));
        p.add(txtBuscar);
        p.add(new JLabel("Tipo:"));
        p.add(cmbTipo);
        p.add(new JLabel("Mostrar:"));
        p.add(cmbEstado);
        p.add(buscar);
        return p;
    }

    @Override
    protected String[] columnas() {
        return new String[]{"Código", "Cuenta", "Tipo", "Nivel", "Ámbito", "Estado"};
    }

    @Override
    protected Class<?>[] tipos() {
        return new Class<?>[]{String.class, String.class, String.class, String.class, String.class, String.class};
    }

    @Override
    protected int[] anchos() {
        return new int[]{130, 330, 90, 90, 190, 80};
    }

    @Override
    protected List<Cuenta> consultar() throws Exception {
        String[] est = {"ACTIVO", "INACTIVO", "TODOS"};
        return dao.cuentas(txtBuscar.getText(), (String) cmbTipo.getSelectedItem(), est[cmbEstado.getSelectedIndex()], usuario);
    }

    @Override
    protected Object[] fila(Cuenta c) {
        return new Object[]{c.codigo(), "    ".repeat(c.idNivel() - 1) + c.nombre(), c.tipo(), c.nivel(),
                c.idSucursal() == null ? "Corporativa" : "Local: " + c.sucursal(), c.estado()};
    }

    @Override
    protected boolean inactivo(Cuenta c) {
        return "INACTIVO".equals(c.estado());
    }

    @Override
    protected String leyenda() {
        return "Corporativas: solo las modifica la Casa Matriz. Solo las analíticas admiten movimientos. En gris: inactivas";
    }

    @Override
    protected void nuevo() {
        formulario(null);
    }

    @Override
    protected void editar(Cuenta c) {
        formulario(c);
    }

    private void formulario(Cuenta c) {
        try {
            JTextField codigo = new JTextField(c == null ? "" : c.codigo(), 16);
            JTextField nombre = new JTextField(c == null ? "" : c.nombre(), 24);
            JComboBox<String> tipo = new JComboBox<>(java.util.Arrays.copyOfRange(TIPOS, 1, TIPOS.length));
            JComboBox<ItemCatalogo> nivel = new JComboBox<>();
            for (ItemCatalogo n : dao.niveles()) {
                nivel.addItem(n);
            }
            JComboBox<Cuenta> padre = new JComboBox<>();
            JComboBox<Object> ambito = new JComboBox<>();
            if (usuario.esAdministradorMatriz()) {
                ambito.addItem("Corporativa");
            }
            for (Sucursal s : dao.sucursalesVisibles(usuario)) {
                ambito.addItem(s);
            }
            Runnable cargarPadres = () -> {
                padre.removeAllItems();
                int n = ((ItemCatalogo) nivel.getSelectedItem()).getId();
                if (n > 1) {
                    try {
                        for (Cuenta p : dao.cuentasPadre(n)) {
                            if (p.tipo().equals(tipo.getSelectedItem())) {
                                padre.addItem(p);
                            }
                        }
                    } catch (Exception e) {
                        Ui.error(this, "No se pudieron cargar las cuentas padre", e);
                    }
                }
                padre.setEnabled(n > 1);
            };
            nivel.addActionListener(e -> cargarPadres.run());
            tipo.addActionListener(e -> cargarPadres.run());
            if (c != null) {
                tipo.setSelectedItem(c.tipo());
                nivel.setSelectedIndex(c.idNivel() - 1);
                cargarPadres.run();
                for (int i = 0; i < padre.getItemCount(); i++) {
                    if (c.idPadre() != null && padre.getItemAt(i).id() == c.idPadre()) {
                        padre.setSelectedIndex(i);
                    }
                }
                ambito.setEnabled(false);
                for (int i = 0; i < ambito.getItemCount(); i++) {
                    Object o = ambito.getItemAt(i);
                    if (c.idSucursal() == null ? o instanceof String : o instanceof Sucursal s && s.id() == c.idSucursal()) {
                        ambito.setSelectedIndex(i);
                    }
                }
            } else {
                cargarPadres.run();
            }
            if (!Ui.pedir(this, c == null ? "Nueva cuenta" : "Editar cuenta",
                    new String[]{"Código *", "Nombre *", "Tipo *", "Nivel *", "Cuenta padre", "Ámbito *"},
                    new JComponent[]{codigo, nombre, tipo, nivel, padre, ambito})) {
                return;
            }
            Cuenta p = (Cuenta) padre.getSelectedItem();
            Object amb = ambito.getSelectedItem();
            Integer idSuc = amb instanceof Sucursal s ? s.id() : null;
            ItemCatalogo n = (ItemCatalogo) nivel.getSelectedItem();
            dao.guardarCuenta(new Cuenta(c == null ? 0 : c.id(), codigo.getText().trim(), nombre.getText(), (String) tipo.getSelectedItem(),
                    n.getId(), n.getNombre(), p == null ? null : p.id(), null, idSuc, null, "ACTIVO", false), usuario);
            buscar();
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar la cuenta", e);
        }
    }

    @Override
    protected void cambiarEstado(Cuenta c) {
        if (Ui.confirmar(this, "¿Cambiar el estado de la cuenta " + c.codigo() + "?")) {
            try {
                dao.cambiarEstadoCuenta(c, usuario);
                buscar();
            } catch (Exception e) {
                Ui.error(this, "No se pudo cambiar el estado", e);
            }
        }
    }
}
