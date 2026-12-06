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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AsientosPanel extends PanelCrud<AsientoFila> {

    private final ContabilidadDAO dao = new ContabilidadDAO();
    private final JComboBox<Gestion> cmbGestion = new JComboBox<>();
    private final JComboBox<String> cmbTipo = new JComboBox<>(new String[]{"TODOS", "INGRESO", "EGRESO", "TRASPASO", "APERTURA", "CIERRE"});
    private final JTextField txtBuscar = new JTextField(18);

    public AsientosPanel(Usuario usuario) {
        super(usuario, Permisos.ASIENTOS);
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
        iniciar();
    }

    @Override
    protected String titulo() {
        return "Asientos contables";
    }

    @Override
    protected JPanel filtros() {
        JButton buscar = new JButton("Buscar");
        buscar.addActionListener(e -> buscar());
        txtBuscar.addActionListener(e -> buscar());
        cmbGestion.addActionListener(e -> buscar());
        cmbTipo.addActionListener(e -> buscar());
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.add(new JLabel("Gestión:"));
        p.add(cmbGestion);
        p.add(new JLabel("Tipo:"));
        p.add(cmbTipo);
        p.add(new JLabel("Glosa:"));
        p.add(txtBuscar);
        p.add(buscar);
        return p;
    }

    @Override
    protected String[] columnas() {
        return new String[]{"N°", "Fecha", "Tipo", "Glosa", "Total (Bs)", "Mon.", "Registró", "Origen", "Estado"};
    }

    @Override
    protected Class<?>[] tipos() {
        return new Class<?>[]{Integer.class, String.class, String.class, String.class, BigDecimal.class, String.class,
                String.class, String.class, String.class};
    }

    @Override
    protected int[] anchos() {
        return new int[]{50, 85, 80, 330, 100, 50, 150, 100, 90};
    }

    @Override
    protected List<AsientoFila> consultar() throws Exception {
        Gestion g = (Gestion) cmbGestion.getSelectedItem();
        return g == null ? new ArrayList<>() : dao.asientos(g.id(), (String) cmbTipo.getSelectedItem(), txtBuscar.getText());
    }

    @Override
    protected Object[] fila(AsientoFila a) {
        return new Object[]{a.id(), a.fecha().format(Ui.FECHA), a.tipo(), a.glosa(), a.total(), a.moneda(), a.usuario(),
                a.origen(), a.estado()};
    }

    @Override
    protected boolean inactivo(AsientoFila a) {
        return "ANULADO".equals(a.estado());
    }

    @Override
    protected String leyenda() {
        return "Editar abre el detalle del asiento. Activar / desactivar anula el asiento seleccionado. En gris: anulados";
    }

    @Override
    protected void nuevo() {
        Gestion g = (Gestion) cmbGestion.getSelectedItem();
        if (g == null) {
            return;
        }
        if (!"ABIERTA".equals(g.estado())) {
            Ui.aviso(this, "La gestión seleccionada está cerrada.");
            return;
        }
        try {
            formulario(g);
        } catch (Exception e) {
            Ui.error(this, "No se pudo abrir el formulario", e);
        }
    }

    private void formulario(Gestion g) throws Exception {
        List<Cuenta> cuentas = dao.cuentasMovimiento(g.idSucursal());
        JComboBox<String> tipo = new JComboBox<>(new String[]{"INGRESO", "EGRESO", "TRASPASO"});
        JTextField fecha = new JTextField(LocalDate.now().format(Ui.FECHA), 10);
        JTextField glosa = new JTextField(36);
        JComboBox<Moneda> moneda = new JComboBox<>(dao.monedas(true).toArray(new Moneda[0]));
        JComboBox<Object> centro = new JComboBox<>();
        JComboBox<Object> objeto = new JComboBox<>();
        centro.addItem("(ninguno)");
        objeto.addItem("(ninguno)");
        for (Centro c : dao.centros()) {
            centro.addItem(c);
        }
        for (Objeto o : dao.objetos()) {
            objeto.addItem(o);
        }
        DefaultTableModel m = Ui.modelo(new String[]{"Cuenta", "Debe", "Haber"}, new Class<?>[]{Object.class, String.class, String.class});
        JTable t = new JTable(m);
        t.setRowHeight(24);
        JComboBox<Cuenta> editorCuenta = new JComboBox<>(cuentas.toArray(new Cuenta[0]));
        t.getColumnModel().getColumn(0).setCellEditor(new DefaultCellEditor(editorCuenta));
        t.getColumnModel().getColumn(0).setPreferredWidth(380);
        for (int i = 0; i < 2; i++) {
            m.addRow(new Object[]{cuentas.get(0), "", ""});
        }
        JLabel cuadre = new JLabel(" ");
        Runnable calcular = () -> {
            BigDecimal d = BigDecimal.ZERO, h = BigDecimal.ZERO;
            try {
                for (int i = 0; i < m.getRowCount(); i++) {
                    d = d.add(num(m.getValueAt(i, 1)));
                    h = h.add(num(m.getValueAt(i, 2)));
                }
                cuadre.setText("Debe " + Ui.dinero(d) + "   Haber " + Ui.dinero(h) + (d.compareTo(h) == 0 ? "   (cuadra)" : "   (no cuadra)"));
            } catch (NumberFormatException e) {
                cuadre.setText("Hay montos con formato inválido");
            }
        };
        m.addTableModelListener(e -> calcular.run());
        JButton mas = new JButton("Agregar línea");
        JButton menos = new JButton("Quitar línea");
        mas.addActionListener(e -> m.addRow(new Object[]{cuentas.get(0), "", ""}));
        menos.addActionListener(e -> {
            if (t.isEditing()) {
                t.getCellEditor().stopCellEditing();
            }
            int f = t.getSelectedRow();
            if (f >= 0) {
                m.removeRow(f);
            }
        });
        JPanel cab = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        cab.add(new JLabel("Tipo"));
        cab.add(tipo);
        cab.add(new JLabel("Fecha"));
        cab.add(fecha);
        cab.add(new JLabel("Moneda"));
        cab.add(moneda);
        JPanel cab2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        cab2.add(new JLabel("Glosa"));
        cab2.add(glosa);
        JPanel cab3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        cab3.add(new JLabel("Centro de costo"));
        cab3.add(centro);
        cab3.add(new JLabel("Objeto del gasto"));
        cab3.add(objeto);
        JPanel arriba = new JPanel(new GridLayout(3, 1));
        arriba.add(cab);
        arriba.add(cab2);
        arriba.add(cab3);
        JPanel abajo = new JPanel(new BorderLayout());
        JPanel bt = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bt.add(mas);
        bt.add(menos);
        abajo.add(bt, BorderLayout.WEST);
        abajo.add(cuadre, BorderLayout.EAST);
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.add(arriba, BorderLayout.NORTH);
        p.add(new JScrollPane(t), BorderLayout.CENTER);
        p.add(abajo, BorderLayout.SOUTH);
        p.setPreferredSize(new Dimension(700, 430));
        if (JOptionPane.showConfirmDialog(this, p, "Nuevo asiento (" + g.anio() + ", " + g.sucursal() + ")",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        if (t.isEditing()) {
            t.getCellEditor().stopCellEditing();
        }
        try {
            List<Linea> lineas = new ArrayList<>();
            for (int i = 0; i < m.getRowCount(); i++) {
                Cuenta c = (Cuenta) m.getValueAt(i, 0);
                lineas.add(new Linea(c.id(), c.codigo(), c.nombre(), num(m.getValueAt(i, 1)), num(m.getValueAt(i, 2))));
            }
            Centro ce = centro.getSelectedItem() instanceof Centro c ? c : null;
            Objeto ob = objeto.getSelectedItem() instanceof Objeto o ? o : null;
            dao.registrarAsiento(new NuevoAsiento(g.id(), Ui.fecha(fecha.getText().trim()), (String) tipo.getSelectedItem(), glosa.getText(),
                    ((Moneda) moneda.getSelectedItem()).id(), ce == null ? null : ce.id(), ob == null ? null : ob.id(), lineas), usuario);
            buscar();
        } catch (java.time.format.DateTimeParseException e) {
            Ui.aviso(this, "La fecha debe tener el formato dd/MM/aaaa.");
        } catch (NumberFormatException e) {
            Ui.aviso(this, "Hay montos con formato inválido.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo registrar el asiento", e);
        }
    }

    private static BigDecimal num(Object o) {
        String s = o == null ? "" : o.toString().trim();
        return s.isEmpty() ? BigDecimal.ZERO : Ui.monto(s);
    }

    @Override
    protected void editar(AsientoFila a) {
        try {
            DefaultTableModel m = Ui.modelo(new String[]{"Código", "Cuenta", "Debe", "Haber"},
                    new Class<?>[]{String.class, String.class, BigDecimal.class, BigDecimal.class});
            for (Linea l : dao.lineas(a.id())) {
                m.addRow(new Object[]{l.codigo(), l.cuenta(), l.debe(), l.haber()});
            }
            JTable t = new JTable(m);
            t.setRowHeight(24);
            t.setDefaultRenderer(BigDecimal.class, Ui.montoRenderer());
            Ui.anchos(t, 110, 330, 100, 100);
            JScrollPane sp = new JScrollPane(t);
            sp.setPreferredSize(new Dimension(680, 220));
            JPanel p = new JPanel(new BorderLayout(0, 6));
            p.add(new JLabel("<html>" + a.tipo() + " del " + a.fecha().format(Ui.FECHA) + ", " + a.origen() + "<br>" + a.glosa() + "</html>"),
                    BorderLayout.NORTH);
            p.add(sp, BorderLayout.CENTER);
            JOptionPane.showMessageDialog(this, p, "Asiento N° " + a.id(), JOptionPane.PLAIN_MESSAGE);
        } catch (Exception e) {
            Ui.error(this, "No se pudo consultar el asiento", e);
        }
    }

    @Override
    protected void cambiarEstado(AsientoFila a) {
        if (Ui.confirmar(this, "¿Anular el asiento N° " + a.id() + "? No se puede revertir.")) {
            try {
                dao.anularAsiento(a.id(), usuario);
                buscar();
            } catch (Exception e) {
                Ui.error(this, "No se pudo anular el asiento", e);
            }
        }
    }
}
