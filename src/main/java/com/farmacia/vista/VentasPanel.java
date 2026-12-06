package com.farmacia.vista;

import com.farmacia.dao.VentaDAO;
import com.farmacia.modelo.Usuario;
import com.farmacia.modelo.Venta;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class VentasPanel extends JPanel {

    private static final String[] ETIQ_ESTADO = {"Todas", "Completadas", "Anuladas"};
    private static final String[] VAL_ESTADO = {"TODOS", "COMPLETADA", "ANULADA"};
    private static final String[] ETIQ_METODO = {"Todos los métodos", "Efectivo", "QR", "Tarjeta", "Transferencia"};
    private static final String[] VAL_METODO = {"TODOS", "EFECTIVO", "QR", "TARJETA", "TRANSFERENCIA"};

    private final Usuario usuario;
    private final VentaDAO dao = new VentaDAO();
    private final boolean puedeModificar;
    private final boolean esAdmin;
    private final JTextField txtDesde = new JTextField(LocalDate.now().minusDays(30).format(Ui.FECHA), 9);
    private final JTextField txtHasta = new JTextField(LocalDate.now().format(Ui.FECHA), 9);
    private final JComboBox<String> cmbEstado = new JComboBox<>(ETIQ_ESTADO);
    private final JComboBox<String> cmbMetodo = new JComboBox<>(ETIQ_METODO);
    private final JButton btnNueva = new JButton("Nueva venta");
    private final JButton btnDetalle = new JButton("Ver detalle");
    private final JButton btnAnular = new JButton("Anular venta");
    private final JLabel lblTotal = new JLabel(" ");
    private final DefaultTableModel modelo = Ui.modelo(
            new String[]{"ID", "Fecha y hora", "Vendedor", "Cliente", "Método", "Total (Bs)", "Estado"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class, Double.class, String.class});
    private final JTable tabla;
    private List<Venta> actuales = new ArrayList<>();

    public VentasPanel(Usuario usuario) {
        this.usuario = usuario;
        this.puedeModificar = Permisos.puedeModificar(usuario.getIdRol(), Permisos.VENTAS);
        this.esAdmin = usuario.getIdRol() == Permisos.ROL_ADMINISTRADOR;
        tabla = crearTabla();

        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        cmbEstado.addActionListener(e -> buscar());
        cmbMetodo.addActionListener(e -> buscar());
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtros.add(new JLabel("Desde:"));
        filtros.add(txtDesde);
        filtros.add(new JLabel("Hasta:"));
        filtros.add(txtHasta);
        filtros.add(cmbEstado);
        filtros.add(cmbMetodo);
        filtros.add(btnBuscar);

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.add(Ui.titulo("Ventas"), BorderLayout.NORTH);
        encabezado.add(filtros, BorderLayout.CENTER);

        btnNueva.addActionListener(e -> nueva());
        btnDetalle.addActionListener(e -> verDetalle());
        btnAnular.addActionListener(e -> anular());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        botones.add(btnNueva);
        botones.add(btnDetalle);
        botones.add(btnAnular);
        JLabel leyenda = new JLabel("Fechas en formato dd/mm/aaaa   |   En gris: ventas anuladas");
        leyenda.setForeground(Color.DARK_GRAY);
        JPanel izquierda = new JPanel(new GridLayout(2, 1));
        izquierda.add(lblTotal);
        izquierda.add(leyenda);
        JPanel pie = new JPanel(new BorderLayout());
        pie.add(izquierda, BorderLayout.WEST);
        pie.add(botones, BorderLayout.EAST);

        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        add(encabezado, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);
        buscar();
    }

    private JTable crearTabla() {
        JTable t = new JTable(modelo) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int fila, int columna) {
                Component c = super.prepareRenderer(renderer, fila, columna);
                if (!isRowSelected(fila) && fila < getRowCount()) {
                    Venta v = actuales.get(convertRowIndexToModel(fila));
                    c.setBackground(Color.WHITE);
                    c.setForeground("ANULADA".equals(v.estado()) ? Color.GRAY : Color.BLACK);
                }
                return c;
            }
        };
        t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(24);
        t.getTableHeader().setReorderingAllowed(false);
        t.getColumnModel().getColumn(5).setCellRenderer(Ui.montoRenderer());
        Ui.anchos(t, 50, 130, 220, 230, 110, 100, 100);
        t.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        t.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && seleccionada() != null) {
                    verDetalle();
                }
            }
        });
        return t;
    }

    private void buscar() {
        LocalDate desde;
        LocalDate hasta;
        try {
            desde = Ui.fecha(txtDesde.getText());
            hasta = Ui.fecha(txtHasta.getText());
        } catch (DateTimeParseException e) {
            Ui.aviso(this, "Las fechas deben tener el formato dd/mm/aaaa (por ejemplo 15/11/2026).");
            return;
        }
        if (desde.isAfter(hasta)) {
            Ui.aviso(this, "La fecha inicial no puede ser posterior a la final.");
            return;
        }
        try {
            actuales = dao.listar(desde, hasta, VAL_ESTADO[cmbEstado.getSelectedIndex()],
                    VAL_METODO[cmbMetodo.getSelectedIndex()]);
            modelo.setRowCount(0);
            BigDecimal suma = BigDecimal.ZERO;
            for (Venta v : actuales) {
                modelo.addRow(new Object[]{v.id(), v.fechaHora().format(Ui.FECHA_HORA), v.vendedor(), v.cliente(),
                        v.metodo(), v.total().doubleValue(), v.estado()});
                if ("COMPLETADA".equals(v.estado())) {
                    suma = suma.add(v.total());
                }
            }
            lblTotal.setText("Ventas: " + actuales.size() + "   |   Monto completado: Bs " + Ui.dinero(suma));
            actualizarBotones();
        } catch (SQLException e) {
            Ui.error(this, "No se pudo consultar las ventas", e);
        }
    }

    private Venta seleccionada() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : actuales.get(tabla.convertRowIndexToModel(fila));
    }

    private void actualizarBotones() {
        Venta v = seleccionada();
        btnNueva.setEnabled(puedeModificar);
        btnDetalle.setEnabled(v != null);
        btnAnular.setEnabled(esAdmin && v != null && "COMPLETADA".equals(v.estado()));
    }

    private void nueva() {
        try {
            VentaDialog d = new VentaDialog(SwingUtilities.getWindowAncestor(this), usuario);
            d.setVisible(true);
            if (d.getIdRegistrada() > 0) {
                mostrarDetalle(d.getIdRegistrada(), "Venta #" + d.getIdRegistrada() + " registrada correctamente",
                        "Comprobante interno de venta (no es una factura)");
                buscar();
            }
        } catch (SQLException e) {
            Ui.error(this, "No se pudo abrir el formulario de venta", e);
        }
    }

    private void verDetalle() {
        Venta v = seleccionada();
        if (v == null) {
            return;
        }
        mostrarDetalle(v.id(), "Detalle de la venta #" + v.id(),
                "Fecha: " + v.fechaHora().format(Ui.FECHA_HORA) + "   |   Cliente: " + v.cliente()
                + "   |   Pago: " + v.metodo() + "   |   Estado: " + v.estado());
    }

    private void mostrarDetalle(int idVenta, String titulo, String resumen) {
        try {
            new DetalleDialog(SwingUtilities.getWindowAncestor(this), titulo, resumen, dao.detalle(idVenta))
                    .setVisible(true);
        } catch (SQLException e) {
            Ui.error(this, "No se pudo leer el detalle", e);
        }
    }

    private void anular() {
        Venta v = seleccionada();
        if (v == null) {
            return;
        }
        if (!Ui.confirmar(this, "¿Anular la venta #" + v.id() + " por Bs " + Ui.dinero(v.total())
                + "?\nEl stock vendido volverá a sus lotes.")) {
            return;
        }
        try {
            dao.anular(v.id(), usuario.getIdPersona());
            buscar();
            Ui.aviso(this, "Venta anulada. El stock fue restaurado.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo anular la venta", e);
        }
    }
}
