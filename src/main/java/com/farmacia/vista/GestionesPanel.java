package com.farmacia.vista;

import com.farmacia.dao.ContabilidadDAO;
import com.farmacia.modelo.Contable.Gestion;
import com.farmacia.modelo.Contable.Moneda;
import com.farmacia.modelo.Contable.Sucursal;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class GestionesPanel extends JPanel {

    private final Usuario usuario;
    private final ContabilidadDAO dao = new ContabilidadDAO();
    private final boolean puedeModificar;
    private List<Gestion> gestiones = new ArrayList<>();
    private List<Moneda> monedas = new ArrayList<>();
    private final DefaultTableModel mGestiones = Ui.modelo(new String[]{"Año", "Sucursal", "Inicio", "Fin", "Estado"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class});
    private final DefaultTableModel mMonedas = Ui.modelo(new String[]{"Código", "Moneda", "Símbolo", "Tipo de cambio (Bs)", "Base", "Estado"},
            new Class<?>[]{String.class, String.class, String.class, String.class, String.class, String.class});
    private final JTable tGestiones = new JTable(mGestiones);
    private final JTable tMonedas = new JTable(mMonedas);

    public GestionesPanel(Usuario usuario) {
        this.usuario = usuario;
        this.puedeModificar = Permisos.puedeModificar(usuario.getIdRol(), Permisos.GESTIONES);
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        add(Ui.titulo("Gestiones contables y monedas"), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Gestiones contables", panelGestiones());
        tabs.addTab("Monedas", panelMonedas());
        add(tabs, BorderLayout.CENTER);
        cargar();
    }

    private JPanel panelGestiones() {
        tGestiones.setRowHeight(24);
        tGestiones.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JButton abrir = new JButton("Abrir gestión");
        JButton cerrar = new JButton("Cerrar gestión");
        JButton apertura = new JButton("Generar apertura");
        abrir.setEnabled(puedeModificar);
        cerrar.setEnabled(puedeModificar);
        apertura.setEnabled(puedeModificar);
        abrir.addActionListener(e -> abrir());
        cerrar.addActionListener(e -> cerrar());
        apertura.addActionListener(e -> apertura());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        botones.add(apertura);
        botones.add(cerrar);
        botones.add(abrir);
        JLabel nota = new JLabel("<html>Cada sucursal trabaja con una sola gestión abierta. Al cerrar se genera el asiento de cierre, "
                + "se abre la gestión siguiente y se traspasan los saldos con un asiento de apertura.</html>");
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.add(new JScrollPane(tGestiones), BorderLayout.CENTER);
        JPanel pie = new JPanel(new BorderLayout());
        pie.add(nota, BorderLayout.CENTER);
        pie.add(botones, BorderLayout.EAST);
        p.add(pie, BorderLayout.SOUTH);
        return p;
    }

    private JPanel panelMonedas() {
        tMonedas.setRowHeight(24);
        tMonedas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JButton nueva = new JButton("Nueva");
        JButton editar = new JButton("Editar");
        JButton estado = new JButton("Activar / desactivar");
        nueva.setEnabled(puedeModificar);
        editar.setEnabled(puedeModificar);
        estado.setEnabled(puedeModificar);
        nueva.addActionListener(e -> editarMoneda(null));
        editar.addActionListener(e -> {
            int f = tMonedas.getSelectedRow();
            if (f >= 0) {
                editarMoneda(monedas.get(f));
            }
        });
        estado.addActionListener(e -> {
            int f = tMonedas.getSelectedRow();
            if (f >= 0) {
                try {
                    dao.cambiarEstadoMoneda(monedas.get(f), usuario.getIdPersona());
                    cargar();
                } catch (Exception ex) {
                    Ui.error(this, "No se pudo cambiar el estado", ex);
                }
            }
        });
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        botones.add(estado);
        botones.add(editar);
        botones.add(nueva);
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.add(new JScrollPane(tMonedas), BorderLayout.CENTER);
        p.add(botones, BorderLayout.SOUTH);
        return p;
    }

    private void cargar() {
        try {
            gestiones = dao.gestiones(usuario);
            mGestiones.setRowCount(0);
            for (Gestion g : gestiones) {
                mGestiones.addRow(new Object[]{g.anio(), g.sucursal(), g.inicio().format(Ui.FECHA), g.fin().format(Ui.FECHA), g.estado()});
            }
            monedas = dao.monedas(false);
            mMonedas.setRowCount(0);
            for (Moneda m : monedas) {
                mMonedas.addRow(new Object[]{m.codigo(), m.nombre(), m.simbolo(), m.tipoCambio().stripTrailingZeros().toPlainString(),
                        m.base() ? "Sí" : "No", m.estado()});
            }
        } catch (Exception e) {
            Ui.error(this, "No se pudo consultar los datos", e);
        }
    }

    private void abrir() {
        try {
            JComboBox<Sucursal> suc = new JComboBox<>(dao.sucursalesVisibles(usuario).toArray(new Sucursal[0]));
            JTextField anio = new JTextField(String.valueOf(LocalDate.now().getYear() + 1), 8);
            if (!Ui.pedir(this, "Abrir gestión", new String[]{"Sucursal", "Año"}, new JComponent[]{suc, anio})) {
                return;
            }
            dao.abrirGestion(usuario, ((Sucursal) suc.getSelectedItem()).id(), Integer.parseInt(anio.getText().trim()));
            cargar();
        } catch (NumberFormatException e) {
            Ui.aviso(this, "El año debe ser un número.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo abrir la gestión", e);
        }
    }

    private Gestion seleccionada() {
        int f = tGestiones.getSelectedRow();
        if (f < 0) {
            Ui.aviso(this, "Seleccione una gestión.");
            return null;
        }
        return gestiones.get(f);
    }

    private void cerrar() {
        Gestion g = seleccionada();
        if (g != null && Ui.confirmar(this, "¿Cerrar la gestión " + g.anio() + " de " + g.sucursal()
                + "?\nSe generará el asiento de cierre y se abrirá la gestión siguiente con el traspaso de saldos.")) {
            try {
                dao.cerrarGestion(usuario, g.id());
                cargar();
                Ui.aviso(this, "Gestión cerrada. Se abrió la gestión " + (g.anio() + 1) + ".");
            } catch (Exception e) {
                Ui.error(this, "No se pudo cerrar la gestión", e);
            }
        }
    }

    private void apertura() {
        Gestion g = seleccionada();
        if (g != null) {
            try {
                dao.generarApertura(usuario, g.id());
                Ui.aviso(this, "Asiento de apertura generado con el traspaso de saldos.");
            } catch (Exception e) {
                Ui.error(this, "No se pudo generar la apertura", e);
            }
        }
    }

    private void editarMoneda(Moneda m) {
        JTextField codigo = new JTextField(m == null ? "" : m.codigo(), 8);
        JTextField nombre = new JTextField(m == null ? "" : m.nombre(), 18);
        JTextField simbolo = new JTextField(m == null ? "" : m.simbolo(), 8);
        JTextField cambio = new JTextField(m == null ? "" : m.tipoCambio().stripTrailingZeros().toPlainString(), 10);
        if (!Ui.pedir(this, m == null ? "Nueva moneda" : "Editar moneda", new String[]{"Código (3 letras) *", "Nombre *", "Símbolo *", "Tipo de cambio en Bs *"},
                new JComponent[]{codigo, nombre, simbolo, cambio})) {
            return;
        }
        try {
            dao.guardarMoneda(new Moneda(m == null ? 0 : m.id(), codigo.getText().trim().toUpperCase(), nombre.getText(),
                    simbolo.getText(), Ui.monto(cambio.getText()), m != null && m.base(), "ACTIVO"), usuario.getIdPersona());
            cargar();
        } catch (NumberFormatException e) {
            Ui.aviso(this, "El tipo de cambio no es un número válido.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo guardar la moneda", e);
        }
    }
}
