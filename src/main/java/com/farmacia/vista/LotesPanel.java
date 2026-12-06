package com.farmacia.vista;

import com.farmacia.dao.LoteDAO;
import com.farmacia.modelo.LoteInfo;
import com.farmacia.modelo.ResumenBaja;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class LotesPanel extends JPanel {

    private static final String[] COLUMNAS = {"ID", "Código", "Medicamento", "Lote", "Vencimiento", "Días",
            "Stock", "Valor (Bs)", "Estado"};
    private static final String[] ETIQ_ESTADO = {"Todos los estados", "Vigente", "Agotado", "Vencido", "Inactivo"};
    private static final String[] VAL_ESTADO = {"TODOS", "VIGENTE", "AGOTADO", "VENCIDO", "INACTIVO"};
    private static final String[] ETIQ_ALERTA = {"Sin filtro de vencimiento", "Ya vencidos",
            "Vencen en 30 días o menos", "Vencen en 90 días o menos"};
    private static final String[] VAL_ALERTA = {"TODOS", "VENCIDOS", "30", "90"};

    private final Usuario usuario;
    private final LoteDAO dao = new LoteDAO();
    private final boolean puedeModificar;
    private final JTextField txtBuscar = new JTextField(18);
    private final JComboBox<String> cmbEstado = new JComboBox<>(ETIQ_ESTADO);
    private final JComboBox<String> cmbAlerta = new JComboBox<>(ETIQ_ALERTA);
    private final JCheckBox chkConStock = new JCheckBox("Solo con stock", true);
    private final JButton btnAjustar = new JButton("Ajustar stock");
    private final JButton btnBaja = new JButton("Dar de baja vencidos");
    private final JLabel lblTotal = new JLabel(" ");
    private final DefaultTableModel modelo = Ui.modelo(COLUMNAS, new Class<?>[]{Integer.class, String.class,
            String.class, String.class, String.class, Integer.class, Integer.class, Double.class, String.class});
    private final JTable tabla;
    private List<LoteInfo> actuales = new ArrayList<>();

    public LotesPanel(Usuario usuario) {
        this.usuario = usuario;
        this.puedeModificar = Permisos.puedeModificar(usuario.getIdRol(), Permisos.LOTES);
        tabla = crearTabla();

        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.addActionListener(e -> {
            txtBuscar.setText("");
            cmbEstado.setSelectedIndex(0);
            cmbAlerta.setSelectedIndex(0);
            chkConStock.setSelected(true);
            buscar();
        });
        txtBuscar.addActionListener(e -> buscar());
        cmbEstado.addActionListener(e -> buscar());
        cmbAlerta.addActionListener(e -> buscar());
        chkConStock.addActionListener(e -> buscar());

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtros.add(new JLabel("Buscar:"));
        filtros.add(txtBuscar);
        filtros.add(cmbEstado);
        filtros.add(cmbAlerta);
        filtros.add(chkConStock);
        filtros.add(btnBuscar);
        filtros.add(btnLimpiar);

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.add(Ui.titulo("Control de lotes y vencimientos"), BorderLayout.NORTH);
        encabezado.add(filtros, BorderLayout.CENTER);

        btnAjustar.addActionListener(e -> ajustar());
        btnBaja.addActionListener(e -> darBaja());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        botones.add(btnAjustar);
        botones.add(btnBaja);
        JLabel leyenda = new JLabel("Rojo: vencido   |   Naranja: vence en 30 días o menos   |   Amarillo: vence en 90 días o menos");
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
                    LoteInfo l = actuales.get(convertRowIndexToModel(fila));
                    Color fondo = Color.WHITE;
                    if (l.stock() > 0 && l.dias() < 0) {
                        fondo = new Color(255, 205, 205);
                    } else if (l.stock() > 0 && l.dias() <= 30) {
                        fondo = new Color(255, 224, 178);
                    } else if (l.stock() > 0 && l.dias() <= 90) {
                        fondo = new Color(255, 249, 196);
                    }
                    c.setBackground(fondo);
                    c.setForeground(l.stock() == 0 ? Color.GRAY : Color.BLACK);
                }
                return c;
            }
        };
        t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(24);
        t.getTableHeader().setReorderingAllowed(false);
        t.getColumnModel().getColumn(7).setCellRenderer(Ui.montoRenderer());
        Ui.anchos(t, 40, 75, 230, 100, 100, 60, 70, 100, 80);
        t.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        return t;
    }

    private void buscar() {
        try {
            actuales = dao.listar(txtBuscar.getText(), VAL_ESTADO[cmbEstado.getSelectedIndex()],
                    VAL_ALERTA[cmbAlerta.getSelectedIndex()], chkConStock.isSelected());
            modelo.setRowCount(0);
            int unidades = 0;
            for (LoteInfo l : actuales) {
                BigDecimal valor = l.precio().multiply(BigDecimal.valueOf(l.stock()));
                modelo.addRow(new Object[]{l.id(), l.codigo(), l.medicamento(), l.nroLote(),
                        l.vencimiento().format(Ui.FECHA), l.dias(), l.stock(), valor.doubleValue(), l.estado()});
                unidades += l.stock();
            }
            lblTotal.setText("Lotes encontrados: " + actuales.size() + "   |   Unidades: " + unidades);
            actualizarBotones();
        } catch (Exception e) {
            Ui.error(this, "No se pudo consultar los lotes", e);
        }
    }

    private LoteInfo seleccionado() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : actuales.get(tabla.convertRowIndexToModel(fila));
    }

    private void actualizarBotones() {
        btnAjustar.setEnabled(puedeModificar && seleccionado() != null);
        btnBaja.setEnabled(puedeModificar);
    }

    private void ajustar() {
        LoteInfo l = seleccionado();
        if (l == null) {
            return;
        }
        JSpinner spStock = new JSpinner(new SpinnerNumberModel(l.stock(), 0, 1000000, 1));
        JTextField txtMotivo = new JTextField(26);
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.add(new JLabel(l.medicamento() + " - lote " + l.nroLote()));
        panel.add(new JLabel("Stock actual en sistema: " + l.stock()));
        panel.add(new JLabel("Stock real contado:"));
        panel.add(spStock);
        panel.add(new JLabel("Motivo del ajuste (obligatorio):"));
        panel.add(txtMotivo);
        int opcion = JOptionPane.showConfirmDialog(this, panel, "Ajustar stock",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            spStock.commitEdit();
            dao.ajustarStock(l.id(), (Integer) spStock.getValue(), usuario.getIdPersona(), txtMotivo.getText());
            buscar();
            Ui.aviso(this, "Stock ajustado correctamente. El cambio quedó registrado en la bitácora.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo ajustar el stock", e);
        }
    }

    private void darBaja() {
        try {
            ResumenBaja r = dao.resumenVencidos();
            if (r.lotes() == 0) {
                Ui.aviso(this, "No hay lotes vencidos con stock. ¡Todo en orden!");
                return;
            }
            String texto = "Se darán de baja " + r.lotes() + " lote(s) vencido(s):\n"
                    + "   Unidades: " + r.unidades() + "\n"
                    + "   Valor estimado de la pérdida: Bs " + Ui.dinero(r.valor())
                    + "\n\nEl stock de esos lotes quedará en cero. ¿Continuar?";
            if (!Ui.confirmar(this, texto)) {
                return;
            }
            ResumenBaja hecho = dao.darBajaVencidos(usuario.getIdPersona());
            buscar();
            Ui.aviso(this, "Baja registrada: " + hecho.lotes() + " lote(s), " + hecho.unidades()
                    + " unidades (Bs " + Ui.dinero(hecho.valor()) + ").");
        } catch (Exception e) {
            Ui.error(this, "No se pudo dar de baja los lotes vencidos", e);
        }
    }
}
