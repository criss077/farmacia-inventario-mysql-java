package com.farmacia.vista;

import com.farmacia.dao.ContabilidadDAO;
import com.farmacia.modelo.Contable.*;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class PresupuestoPanel extends JPanel {

    private final Usuario usuario;
    private final ContabilidadDAO dao = new ContabilidadDAO();
    private final JComboBox<Gestion> cmbGestion = new JComboBox<>();
    private final DefaultTableModel modelo = Ui.modelo(
            new String[]{"Centro de costo", "Objeto del gasto", "Asignado", "Modificaciones", "Vigente", "Ejecutado", "Saldo", "% ejec."},
            new Class<?>[]{String.class, String.class, BigDecimal.class, BigDecimal.class, BigDecimal.class, BigDecimal.class, BigDecimal.class, String.class});
    private final JTable tabla = new JTable(modelo);
    private List<PresupuestoFila> filas = new ArrayList<>();

    public PresupuestoPanel(Usuario usuario) {
        this.usuario = usuario;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        add(Ui.titulo("Presupuesto por centro de costo y objeto del gasto"), BorderLayout.NORTH);
        try {
            for (Gestion g : dao.gestiones(usuario)) {
                cmbGestion.addItem(g);
            }
        } catch (Exception e) {
            Ui.error(this, "No se pudieron cargar las gestiones", e);
        }
        for (int i = 0; i < cmbGestion.getItemCount(); i++) {
            Gestion g = cmbGestion.getItemAt(i);
            if (g.idSucursal() == usuario.getIdSucursal() && "ABIERTA".equals(g.estado())) {
                cmbGestion.setSelectedIndex(i);
            }
        }
        cmbGestion.addActionListener(e -> cargar());
        JButton asignar = new JButton("Asignar presupuesto");
        JButton modificar = new JButton("Modificar (solo Casa Matriz)");
        boolean escribe = Permisos.puedeModificar(usuario.getIdRol(), Permisos.PRESUPUESTO);
        asignar.setEnabled(escribe);
        modificar.setEnabled(usuario.esAdministradorMatriz());
        asignar.addActionListener(e -> asignar());
        modificar.addActionListener(e -> modificar());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.add(new JLabel("Gestión:"));
        top.add(cmbGestion);
        top.add(asignar);
        top.add(modificar);
        tabla.setRowHeight(24);
        tabla.setDefaultRenderer(BigDecimal.class, Ui.montoRenderer());
        Ui.anchos(tabla, 150, 190, 90, 100, 90, 90, 90, 70);
        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.add(top, BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla), BorderLayout.CENTER);
        centro.add(new JLabel("Un egreso que supere el saldo vigente se rechaza hasta que la Casa Matriz autorice una modificación."),
                BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
        cargar();
    }

    private void cargar() {
        modelo.setRowCount(0);
        Gestion g = (Gestion) cmbGestion.getSelectedItem();
        if (g == null) {
            return;
        }
        try {
            filas = dao.presupuestos(g.id());
            for (PresupuestoFila f : filas) {
                modelo.addRow(new Object[]{f.centro(), f.objeto(), f.asignado(), f.modificaciones(), f.vigente(), f.ejecutado(),
                        f.saldo(), f.porcentaje().stripTrailingZeros().toPlainString() + "%"});
            }
        } catch (Exception e) {
            Ui.error(this, "No se pudo consultar el presupuesto", e);
        }
    }

    private void asignar() {
        Gestion g = (Gestion) cmbGestion.getSelectedItem();
        if (g == null) {
            return;
        }
        try {
            JComboBox<Centro> centro = new JComboBox<>(dao.centros().toArray(new Centro[0]));
            JComboBox<Objeto> objeto = new JComboBox<>(dao.objetos().toArray(new Objeto[0]));
            JTextField monto = new JTextField(10);
            if (Ui.pedir(this, "Asignar presupuesto " + g.anio(), new String[]{"Centro de costo", "Objeto del gasto", "Monto (Bs)"},
                    new JComponent[]{centro, objeto, monto})) {
                dao.asignarPresupuesto(g.id(), ((Centro) centro.getSelectedItem()).id(), ((Objeto) objeto.getSelectedItem()).id(),
                        Ui.monto(monto.getText()), usuario);
                cargar();
            }
        } catch (NumberFormatException e) {
            Ui.aviso(this, "El monto no es válido.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo asignar el presupuesto", e);
        }
    }

    private void modificar() {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            Ui.aviso(this, "Seleccione una partida.");
            return;
        }
        JTextField monto = new JTextField(10);
        JTextField motivo = new JTextField(24);
        if (Ui.pedir(this, "Modificar presupuesto", new String[]{"Monto (+ aumenta, - reduce)", "Motivo"}, new JComponent[]{monto, motivo})) {
            try {
                dao.modificarPresupuesto(filas.get(f).id(), Ui.monto(monto.getText()), motivo.getText(), usuario);
                cargar();
            } catch (NumberFormatException e) {
                Ui.aviso(this, "El monto no es válido.");
            } catch (Exception e) {
                Ui.error(this, "No se pudo modificar el presupuesto", e);
            }
        }
    }
}
