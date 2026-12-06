package com.farmacia.vista;

import com.farmacia.dao.ContabilidadDAO;
import com.farmacia.modelo.Contable.Sucursal;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class SucursalesPanel extends PanelCrud<Sucursal> {

    private final ContabilidadDAO dao = new ContabilidadDAO();

    public SucursalesPanel(Usuario usuario) {
        super(usuario, Permisos.SUCURSALES);
        iniciar();
    }

    @Override
    protected String titulo() {
        return "Sucursales";
    }

    @Override
    protected JPanel filtros() {
        return new JPanel(new FlowLayout(FlowLayout.LEFT));
    }

    @Override
    protected String[] columnas() {
        return new String[]{"ID", "Sucursal", "Ciudad", "Dirección", "Gerente", "Tipo", "Estado"};
    }

    @Override
    protected Class<?>[] tipos() {
        return new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class, String.class, String.class};
    }

    @Override
    protected int[] anchos() {
        return new int[]{40, 200, 170, 230, 200, 110, 80};
    }

    @Override
    protected List<Sucursal> consultar() throws Exception {
        List<Sucursal> todas = dao.sucursales(false);
        return usuario.esMatriz() ? todas : todas.stream().filter(s -> s.id() == usuario.getIdSucursal()).toList();
    }

    @Override
    protected Object[] fila(Sucursal s) {
        return new Object[]{s.id(), s.nombre(), s.ciudad(), s.direccion() == null ? "" : s.direccion(),
                s.gerente() == null ? "" : s.gerente(), s.matriz() ? "Casa Matriz" : "Sucursal", s.estado()};
    }

    @Override
    protected boolean inactivo(Sucursal s) {
        return "INACTIVO".equals(s.estado());
    }

    @Override
    protected void nuevo() {
        editar(null);
    }

    @Override
    protected void editar(Sucursal s) {
        if (!usuario.esAdministradorMatriz()) {
            Ui.aviso(this, "Solo el administrador de la Casa Matriz puede modificar sucursales.");
            return;
        }
        try {
            JTextField nombre = new JTextField(s == null ? "" : s.nombre(), 22);
            JTextField ciudad = new JTextField(s == null ? "" : s.ciudad(), 22);
            JTextField direccion = new JTextField(s == null || s.direccion() == null ? "" : s.direccion(), 22);
            JComboBox<ItemCatalogo> gerente = new JComboBox<>();
            for (ItemCatalogo i : dao.usuariosActivos()) {
                gerente.addItem(i);
                if (s != null && s.idGerente() != null && s.idGerente() == i.getId()) {
                    gerente.setSelectedItem(i);
                }
            }
            if (!Ui.pedir(this, s == null ? "Nueva sucursal" : "Editar sucursal",
                    new String[]{"Nombre *", "Ciudad *", "Dirección", "Gerente"}, new JComponent[]{nombre, ciudad, direccion, gerente})) {
                return;
            }
            ItemCatalogo g = (ItemCatalogo) gerente.getSelectedItem();
            dao.guardarSucursal(new Sucursal(s == null ? 0 : s.id(), nombre.getText(), ciudad.getText(), direccion.getText(),
                    g == null ? null : g.getId(), null, false, "ACTIVO"), usuario.getIdPersona());
            buscar();
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar la sucursal", e);
        }
    }

    @Override
    protected void cambiarEstado(Sucursal s) {
        if (!usuario.esAdministradorMatriz()) {
            Ui.aviso(this, "Solo el administrador de la Casa Matriz puede modificar sucursales.");
            return;
        }
        if (Ui.confirmar(this, "¿Cambiar el estado de " + s.nombre() + "?")) {
            try {
                dao.cambiarEstadoSucursal(s, usuario.getIdPersona());
                buscar();
            } catch (Exception e) {
                Ui.error(this, "No se pudo cambiar el estado", e);
            }
        }
    }
}
