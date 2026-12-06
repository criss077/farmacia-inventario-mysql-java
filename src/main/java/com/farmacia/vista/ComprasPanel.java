package com.farmacia.vista;

import com.farmacia.dao.CatalogoDAO;
import com.farmacia.dao.CompraDAO;
import com.farmacia.dao.MedicamentoDAO;
import com.farmacia.modelo.Compra;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.Medicamento;
import com.farmacia.modelo.Usuario;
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

public class ComprasPanel extends JPanel {

    private static final String[] ETIQ_ESTADO = {"Todas", "Registradas", "Anuladas"};
    private static final String[] VAL_ESTADO = {"TODOS", "REGISTRADA", "ANULADA"};

    private final Usuario usuario;
    private final CompraDAO dao = new CompraDAO();
    private final boolean puedeModificar;
    private final boolean esAdmin;
    private final JTextField txtDesde = new JTextField(LocalDate.now().minusDays(365).format(Ui.FECHA), 9);
    private final JTextField txtHasta = new JTextField(LocalDate.now().format(Ui.FECHA), 9);
    private final JComboBox<ItemCatalogo> cmbProveedor = new JComboBox<>();
    private final JComboBox<String> cmbEstado = new JComboBox<>(ETIQ_ESTADO);
    private final JButton btnNueva = new JButton("Nueva compra");
    private final JButton btnDetalle = new JButton("Ver detalle");
    private final JButton btnAnular = new JButton("Anular compra");
    private final JLabel lblTotal = new JLabel(" ");
    private final DefaultTableModel modelo = Ui.modelo(
            new String[]{"ID", "Fecha", "Proveedor", "Registrado por", "Total (Bs)", "Estado"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, Double.class, String.class});
    private final JTable tabla;
    private List<Compra> actuales = new ArrayList<>();

    public ComprasPanel(Usuario usuario) {
        this.usuario = usuario;
        this.puedeModificar = Permisos.puedeModificar(usuario.getIdRol(), Permisos.COMPRAS);
        this.esAdmin = usuario.getIdRol() == Permisos.ROL_ADMINISTRADOR;
        tabla = crearTabla();

        cmbProveedor.addItem(new ItemCatalogo(0, "Todos los proveedores"));
        try {
            for (ItemCatalogo p : new CatalogoDAO().proveedores()) {
                cmbProveedor.addItem(p);
            }
        } catch (SQLException e) {
            Ui.error(this, "No se pudieron cargar los proveedores", e);
        }

        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        cmbProveedor.addActionListener(e -> buscar());
        cmbEstado.addActionListener(e -> buscar());
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtros.add(new JLabel("Desde:"));
        filtros.add(txtDesde);
        filtros.add(new JLabel("Hasta:"));
        filtros.add(txtHasta);
        filtros.add(cmbProveedor);
        filtros.add(cmbEstado);
        filtros.add(btnBuscar);

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.add(Ui.titulo("Compras a proveedores"), BorderLayout.NORTH);
        encabezado.add(filtros, BorderLayout.CENTER);

        btnNueva.addActionListener(e -> nueva());
        btnDetalle.addActionListener(e -> verDetalle());
        btnAnular.addActionListener(e -> anular());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        botones.add(btnNueva);
        botones.add(btnDetalle);
        botones.add(btnAnular);
        JLabel leyenda = new JLabel("Fechas en formato dd/mm/aaaa   |   En gris: compras anuladas");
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
                    Compra co = actuales.get(convertRowIndexToModel(fila));
                    c.setBackground(Color.WHITE);
                    c.setForeground("ANULADA".equals(co.estado()) ? Color.GRAY : Color.BLACK);
                }
                return c;
            }
        };
        t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(24);
        t.getTableHeader().setReorderingAllowed(false);
        t.getColumnModel().getColumn(4).setCellRenderer(Ui.montoRenderer());
        Ui.anchos(t, 50, 100, 300, 220, 110, 100);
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
            ItemCatalogo prov = (ItemCatalogo) cmbProveedor.getSelectedItem();
            actuales = dao.listar(desde, hasta, prov == null ? 0 : prov.getId(), VAL_ESTADO[cmbEstado.getSelectedIndex()]);
            modelo.setRowCount(0);
            BigDecimal suma = BigDecimal.ZERO;
            for (Compra c : actuales) {
                modelo.addRow(new Object[]{c.id(), c.fecha().format(Ui.FECHA), c.proveedor(), c.usuario(),
                        c.total().doubleValue(), c.estado()});
                if ("REGISTRADA".equals(c.estado())) {
                    suma = suma.add(c.total());
                }
            }
            lblTotal.setText("Compras: " + actuales.size() + "   |   Monto registrado: Bs " + Ui.dinero(suma));
            actualizarBotones();
        } catch (SQLException e) {
            Ui.error(this, "No se pudo consultar las compras", e);
        }
    }

    private Compra seleccionada() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : actuales.get(tabla.convertRowIndexToModel(fila));
    }

    private void actualizarBotones() {
        Compra c = seleccionada();
        btnNueva.setEnabled(puedeModificar);
        btnDetalle.setEnabled(c != null);
        btnAnular.setEnabled(esAdmin && c != null && "REGISTRADA".equals(c.estado()));
    }

    private void nueva() {
        try {
            List<ItemCatalogo> proveedores = new CatalogoDAO().proveedoresActivos();
            if (proveedores.isEmpty()) {
                Ui.aviso(this, "No hay proveedores activos. Registre uno primero.");
                return;
            }
            List<ItemCatalogo> medicamentos = new ArrayList<>();
            for (Medicamento m : new MedicamentoDAO().listar("", 0, "ACTIVO")) {
                medicamentos.add(new ItemCatalogo(m.getId(), m.getNombreComercial()));
            }
            CompraDialog d = new CompraDialog(SwingUtilities.getWindowAncestor(this), usuario, proveedores, medicamentos);
            d.setVisible(true);
            if (d.getIdRegistrada() > 0) {
                buscar();
            }
        } catch (SQLException e) {
            Ui.error(this, "No se pudo abrir el formulario de compra", e);
        }
    }

    private void verDetalle() {
        Compra c = seleccionada();
        if (c == null) {
            return;
        }
        try {
            new DetalleDialog(SwingUtilities.getWindowAncestor(this), "Detalle de la compra #" + c.id(),
                    "Proveedor: " + c.proveedor() + "   |   Fecha: " + c.fecha().format(Ui.FECHA)
                    + "   |   Estado: " + c.estado(), dao.detalle(c.id())).setVisible(true);
        } catch (SQLException e) {
            Ui.error(this, "No se pudo leer el detalle", e);
        }
    }

    private void anular() {
        Compra c = seleccionada();
        if (c == null) {
            return;
        }
        if (!Ui.confirmar(this, "¿Anular la compra #" + c.id() + "?\nSe descontará del stock lo que ingresó.")) {
            return;
        }
        try {
            dao.anular(c.id(), usuario.getIdPersona());
            buscar();
            Ui.aviso(this, "Compra anulada. El stock fue revertido.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo anular la compra", e);
        }
    }
}
