package com.farmacia.vista;

import com.farmacia.dao.CatalogoDAO;
import com.farmacia.dao.LogDAO;
import com.farmacia.dao.MedicamentoDAO;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.Medicamento;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MedicamentosPanel extends JPanel {

    private static final String[] COLUMNAS = {"ID", "Código", "Nombre comercial", "Principio activo",
            "Presentación", "Precio (Bs)", "Stock mín.", "Stock actual", "Receta", "Categoría",
            "Laboratorio", "Estado"};
    private static final String[] ETIQUETAS_ESTADO = {"Activos", "Inactivos", "Todos"};
    private static final String[] VALORES_ESTADO = {"ACTIVO", "INACTIVO", "TODOS"};

    private final Usuario usuario;
    private final MedicamentoDAO dao = new MedicamentoDAO();
    private final CatalogoDAO catalogoDAO = new CatalogoDAO();
    private final LogDAO logDAO = new LogDAO();
    private final boolean puedeModificar;

    private final JTextField txtBuscar = new JTextField(22);
    private final JComboBox<ItemCatalogo> cmbCategoria = new JComboBox<>();
    private final JComboBox<String> cmbEstado = new JComboBox<>(ETIQUETAS_ESTADO);
    private final JButton btnNuevo = new JButton("Nuevo");
    private final JButton btnEditar = new JButton("Editar");
    private final JButton btnEstado = new JButton("Desactivar");
    private final JLabel lblTotal = new JLabel(" ");
    private final DefaultTableModel modelo;
    private final JTable tabla;

    private List<ItemCatalogo> categorias = new ArrayList<>();
    private List<ItemCatalogo> laboratorios = new ArrayList<>();
    private List<Medicamento> actuales = new ArrayList<>();

    public MedicamentosPanel(Usuario usuario) {
        this.usuario = usuario;
        this.puedeModificar = Permisos.puedeModificar(usuario.getIdRol(), Permisos.MEDICAMENTOS);

        modelo = new DefaultTableModel(COLUMNAS, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columna) {
                return switch (columna) {
                    case 0, 6, 7 -> Integer.class;
                    case 5 -> Double.class;
                    default -> String.class;
                };
            }
        };
        tabla = crearTabla();

        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        add(construirEncabezado(), BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(construirPie(), BorderLayout.SOUTH);

        cargarCatalogos();
        cmbEstado.addActionListener(e -> buscar());
        cmbCategoria.addActionListener(e -> buscar());
        buscar();
    }

    private JTable crearTabla() {
        JTable t = new JTable(modelo) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int fila, int columna) {
                Component c = super.prepareRenderer(renderer, fila, columna);
                if (!isRowSelected(fila) && fila < getRowCount()) {
                    Medicamento m = actuales.get(convertRowIndexToModel(fila));
                    if ("INACTIVO".equals(m.getEstado())) {
                        c.setBackground(Color.WHITE);
                        c.setForeground(Color.GRAY);
                    } else if (m.getStockTotal() < m.getStockMinimo()) {
                        c.setBackground(new Color(255, 228, 225));
                        c.setForeground(Color.BLACK);
                    } else {
                        c.setBackground(Color.WHITE);
                        c.setForeground(Color.BLACK);
                    }
                }
                return c;
            }
        };
        t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(24);
        t.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer precio = new DefaultTableCellRenderer() {
            {
                setHorizontalAlignment(SwingConstants.RIGHT);
            }

            @Override
            protected void setValue(Object valor) {
                setText(valor == null ? "" : String.format(Locale.US, "%.2f", ((Number) valor).doubleValue()));
            }
        };
        t.getColumnModel().getColumn(5).setCellRenderer(precio);

        int[] anchos = {35, 70, 175, 145, 125, 75, 65, 80, 50, 200, 165, 65};
        for (int i = 0; i < anchos.length; i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        t.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);

        t.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        t.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && puedeModificar && seleccionado() != null) {
                    editar();
                }
            }
        });
        return t;
    }

    private JPanel construirEncabezado() {
        JLabel titulo = new JLabel("Gestión de medicamentos");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 18f));

        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.addActionListener(e -> limpiar());
        txtBuscar.addActionListener(e -> buscar());

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtros.add(new JLabel("Buscar:"));
        filtros.add(txtBuscar);
        filtros.add(new JLabel("Categoría:"));
        filtros.add(cmbCategoria);
        filtros.add(new JLabel("Mostrar:"));
        filtros.add(cmbEstado);
        filtros.add(btnBuscar);
        filtros.add(btnLimpiar);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(titulo, BorderLayout.NORTH);
        panel.add(filtros, BorderLayout.CENTER);
        return panel;
    }

    private JPanel construirPie() {
        btnNuevo.addActionListener(e -> nuevo());
        btnEditar.addActionListener(e -> editar());
        btnEstado.addActionListener(e -> cambiarEstado());

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        botones.add(btnNuevo);
        botones.add(btnEditar);
        botones.add(btnEstado);

        JLabel leyenda = new JLabel("Filas en rojo: stock por debajo del mínimo   |   En gris: inactivos");
        leyenda.setForeground(Color.DARK_GRAY);
        JPanel izquierda = new JPanel(new GridLayout(2, 1));
        izquierda.add(lblTotal);
        izquierda.add(leyenda);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(izquierda, BorderLayout.WEST);
        panel.add(botones, BorderLayout.EAST);
        return panel;
    }

    private void cargarCatalogos() {
        try {
            categorias = catalogoDAO.categorias();
            laboratorios = catalogoDAO.laboratorios();
        } catch (SQLException e) {
            error("No se pudieron cargar las categorías y laboratorios", e);
        }
        cmbCategoria.addItem(new ItemCatalogo(0, "Todas las categorías"));
        for (ItemCatalogo c : categorias) {
            cmbCategoria.addItem(c);
        }
    }

    private void buscar() {
        try {
            ItemCatalogo categoria = (ItemCatalogo) cmbCategoria.getSelectedItem();
            int idCategoria = categoria == null ? 0 : categoria.getId();
            actuales = dao.listar(txtBuscar.getText(), idCategoria, VALORES_ESTADO[cmbEstado.getSelectedIndex()]);
            modelo.setRowCount(0);
            for (Medicamento m : actuales) {
                modelo.addRow(new Object[]{m.getId(), m.getCodigo(), m.getNombreComercial(),
                        m.getPrincipioActivo(), m.getPresentacion(), m.getPrecioVenta().doubleValue(),
                        m.getStockMinimo(), m.getStockTotal(), m.isRequiereReceta() ? "Sí" : "No",
                        m.getCategoria(), m.getLaboratorio(), m.getEstado()});
            }
            lblTotal.setText("Medicamentos encontrados: " + actuales.size());
            actualizarBotones();
        } catch (SQLException e) {
            error("No se pudo consultar los medicamentos", e);
        }
    }

    private void limpiar() {
        txtBuscar.setText("");
        cmbEstado.setSelectedIndex(0);
        cmbCategoria.setSelectedIndex(0);
        buscar();
    }

    private Medicamento seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        return actuales.get(tabla.convertRowIndexToModel(fila));
    }

    private void actualizarBotones() {
        Medicamento m = seleccionado();
        btnNuevo.setEnabled(puedeModificar);
        btnEditar.setEnabled(puedeModificar && m != null);
        btnEstado.setEnabled(puedeModificar && m != null);
        btnEstado.setText(m != null && "INACTIVO".equals(m.getEstado()) ? "Reactivar" : "Desactivar");
    }

    private Window ventana() {
        return SwingUtilities.getWindowAncestor(this);
    }

    private void nuevo() {
        MedicamentoDialog dialogo = new MedicamentoDialog(ventana(), null, categorias, laboratorios, dao);
        dialogo.setVisible(true);
        Medicamento m = dialogo.getResultado();
        if (m == null) {
            return;
        }
        try {
            dao.insertar(m);
            logDAO.registrar(usuario.getIdPersona(), "CREAR_MEDICAMENTO", "medicamento",
                    "Medicamento " + m.getCodigo() + " creado");
            buscar();
            JOptionPane.showMessageDialog(this, "Medicamento registrado correctamente.");
        } catch (SQLException e) {
            error(mensajeGuardado(e), e);
        }
    }

    private void editar() {
        Medicamento anterior = seleccionado();
        if (anterior == null) {
            return;
        }
        MedicamentoDialog dialogo = new MedicamentoDialog(ventana(), anterior, categorias, laboratorios, dao);
        dialogo.setVisible(true);
        Medicamento m = dialogo.getResultado();
        if (m == null) {
            return;
        }
        try {
            dao.actualizar(m);
            logDAO.registrar(usuario.getIdPersona(), "EDITAR_MEDICAMENTO", "medicamento",
                    "Medicamento " + m.getCodigo() + " modificado");
            if (anterior.getPrecioVenta().compareTo(m.getPrecioVenta()) != 0) {
                logDAO.registrar(usuario.getIdPersona(), "ACTUALIZAR_PRECIO", "medicamento",
                        m.getCodigo() + " precio actualizado de " + anterior.getPrecioVenta().toPlainString()
                        + " a " + m.getPrecioVenta().toPlainString());
            }
            buscar();
            JOptionPane.showMessageDialog(this, "Medicamento actualizado correctamente.");
        } catch (SQLException e) {
            error(mensajeGuardado(e), e);
        }
    }

    private void cambiarEstado() {
        Medicamento m = seleccionado();
        if (m == null) {
            return;
        }
        boolean desactivar = "ACTIVO".equals(m.getEstado());
        String pregunta;
        if (desactivar) {
            pregunta = "¿Desactivar \"" + m.getNombreComercial() + "\"?";
            if (m.getStockTotal() > 0) {
                pregunta += "\nTodavía tiene " + m.getStockTotal() + " unidades vigentes en stock.";
            }
        } else {
            pregunta = "¿Reactivar \"" + m.getNombreComercial() + "\"?";
        }
        int opcion = JOptionPane.showConfirmDialog(this, pregunta, "Confirmar",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opcion != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            String nuevoEstado = desactivar ? "INACTIVO" : "ACTIVO";
            dao.cambiarEstado(m.getId(), nuevoEstado);
            logDAO.registrar(usuario.getIdPersona(), desactivar ? "DESACTIVAR_MEDICAMENTO" : "REACTIVAR_MEDICAMENTO",
                    "medicamento", "Medicamento " + m.getCodigo() + " pasó a " + nuevoEstado);
            buscar();
        } catch (SQLException e) {
            error("No se pudo cambiar el estado", e);
        }
    }

    private String mensajeGuardado(SQLException e) {
        if (e.getErrorCode() == 1062) {
            return "Ya existe un medicamento con ese código";
        }
        return "No se pudo guardar el medicamento";
    }

    private void error(String mensaje, SQLException e) {
        JOptionPane.showMessageDialog(this, mensaje + ":\n" + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
