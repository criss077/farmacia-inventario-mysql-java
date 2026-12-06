package com.farmacia.vista;

import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public abstract class PanelCrud<T> extends JPanel {

    protected final Usuario usuario;
    protected final boolean puedeModificar;
    protected List<T> actuales = new ArrayList<>();

    private DefaultTableModel modelo;
    private JTable tabla;
    private final JButton btnNuevo = new JButton("Nuevo");
    private final JButton btnEditar = new JButton("Editar");
    private final JButton btnEstado = new JButton("Desactivar");
    private final JLabel lblTotal = new JLabel(" ");

    protected PanelCrud(Usuario usuario, String modulo) {
        this.usuario = usuario;
        this.puedeModificar = Permisos.puedeModificar(usuario.getIdRol(), modulo);
    }

    protected abstract String titulo();

    protected abstract JPanel filtros();

    protected abstract String[] columnas();

    protected abstract Class<?>[] tipos();

    protected abstract int[] anchos();

    protected abstract List<T> consultar() throws Exception;

    protected abstract Object[] fila(T item);

    protected abstract boolean inactivo(T item);

    protected abstract void nuevo();

    protected abstract void editar(T item);

    protected abstract void cambiarEstado(T item);

    protected List<JButton> extras() {
        return List.of();
    }

    protected boolean alerta(T item) {
        return false;
    }

    protected String etiquetaTotal() {
        return "Registros encontrados: ";
    }

    protected String leyenda() {
        return "En gris: inactivos";
    }

    protected final void iniciar() {
        modelo = Ui.modelo(columnas(), tipos());
        tabla = new JTable(modelo) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int fila, int columna) {
                Component c = super.prepareRenderer(renderer, fila, columna);
                if (!isRowSelected(fila) && fila < getRowCount()) {
                    T item = actuales.get(convertRowIndexToModel(fila));
                    c.setBackground(alerta(item) ? new Color(255, 228, 225) : Color.WHITE);
                    c.setForeground(inactivo(item) ? Color.GRAY : Color.BLACK);
                }
                return c;
            }
        };
        tabla.setAutoCreateRowSorter(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        tabla.getTableHeader().setReorderingAllowed(false);
        Ui.anchos(tabla, anchos());
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && puedeModificar && seleccionado() != null) {
                    editar(seleccionado());
                }
            }
        });

        btnNuevo.addActionListener(e -> nuevo());
        btnEditar.addActionListener(e -> {
            if (seleccionado() != null) {
                editar(seleccionado());
            }
        });
        btnEstado.addActionListener(e -> {
            if (seleccionado() != null) {
                cambiarEstado(seleccionado());
            }
        });

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        extras().forEach(botones::add);
        botones.add(btnNuevo);
        botones.add(btnEditar);
        botones.add(btnEstado);
        JLabel nota = new JLabel(leyenda());
        nota.setForeground(Color.DARK_GRAY);
        JPanel izquierda = new JPanel(new GridLayout(2, 1));
        izquierda.add(lblTotal);
        izquierda.add(nota);
        JPanel pie = new JPanel(new BorderLayout());
        pie.add(izquierda, BorderLayout.WEST);
        pie.add(botones, BorderLayout.EAST);

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.add(Ui.titulo(titulo()), BorderLayout.NORTH);
        encabezado.add(filtros(), BorderLayout.CENTER);

        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        add(encabezado, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);
        buscar();
    }

    protected final void buscar() {
        try {
            actuales = consultar();
            modelo.setRowCount(0);
            for (T item : actuales) {
                modelo.addRow(fila(item));
            }
            lblTotal.setText(etiquetaTotal() + actuales.size());
            actualizarBotones();
        } catch (Exception e) {
            Ui.error(this, "No se pudo consultar los datos", e);
        }
    }

    protected final T seleccionado() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : actuales.get(tabla.convertRowIndexToModel(fila));
    }

    protected final Window ventana() {
        return SwingUtilities.getWindowAncestor(this);
    }

    protected final void actualizarBotones() {
        T item = seleccionado();
        btnNuevo.setEnabled(puedeModificar);
        btnEditar.setEnabled(puedeModificar && item != null);
        btnEstado.setEnabled(puedeModificar && item != null);
        extras().forEach(b -> b.setEnabled(puedeModificar && item != null));
        btnEstado.setText(item != null && inactivo(item) ? "Reactivar" : "Desactivar");
    }
}
