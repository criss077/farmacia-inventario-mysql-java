package com.farmacia.vista;

import com.farmacia.dao.ConsultaDAO;
import com.farmacia.dao.LogDAO;
import com.farmacia.modelo.ConsultaDef;
import com.farmacia.modelo.ResultadoConsulta;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Csv;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ConsultasPanel extends JPanel {

    private final Usuario usuario;
    private final ConsultaDAO dao = new ConsultaDAO();
    private final LogDAO logDAO = new LogDAO();
    private final JComboBox<ConsultaDef> cmbConsulta = new JComboBox<>(ConsultaDAO.catalogo().toArray(new ConsultaDef[0]));
    private final JLabel lblDescripcion = new JLabel(" ");
    private final JPanel panelParams = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final List<JTextField> campos = new ArrayList<>();
    private final JTable tabla = new JTable();
    private final JLabel lblEstado = new JLabel(" ");
    private final JButton btnEjecutar = new JButton("Ejecutar");
    private final JButton btnPlan = new JButton("Ver plan (EXPLAIN)");
    private final JButton btnCsv = new JButton("Exportar CSV");
    private ResultadoConsulta ultimo;

    public ConsultasPanel(Usuario usuario) {
        this.usuario = usuario;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        selector.add(new JLabel("Consulta:"));
        cmbConsulta.setPrototypeDisplayValue(new ConsultaDef("RP00", "x".repeat(55), "", "", List.of()));
        selector.add(cmbConsulta);
        selector.add(btnEjecutar);
        selector.add(btnPlan);
        selector.add(btnCsv);

        lblDescripcion.setForeground(Color.DARK_GRAY);
        lblDescripcion.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        JPanel norte = new JPanel(new GridLayout(0, 1));
        norte.add(Ui.titulo("Consultas y reportes"));
        norte.add(selector);
        norte.add(lblDescripcion);
        norte.add(panelParams);

        tabla.setRowHeight(24);
        tabla.setAutoCreateRowSorter(true);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tabla.getTableHeader().setReorderingAllowed(false);

        add(norte, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(lblEstado, BorderLayout.SOUTH);

        cmbConsulta.addActionListener(e -> cambiarConsulta());
        btnEjecutar.addActionListener(e -> ejecutar(false));
        btnPlan.addActionListener(e -> ejecutar(true));
        btnCsv.addActionListener(e -> exportar());
        btnCsv.setEnabled(false);
        cambiarConsulta();
    }

    private ConsultaDef actual() {
        return (ConsultaDef) cmbConsulta.getSelectedItem();
    }

    private void cambiarConsulta() {
        ConsultaDef c = actual();
        lblDescripcion.setText(c.descripcion());
        panelParams.removeAll();
        campos.clear();
        for (ConsultaDef.Param p : c.params()) {
            JTextField t = new JTextField(p.defecto(), p.tipo() == ConsultaDef.Tipo.TEXTO ? 14 : 9);
            t.addActionListener(e -> ejecutar(false));
            campos.add(t);
            panelParams.add(new JLabel(p.etiqueta() + ":"));
            panelParams.add(t);
        }
        panelParams.revalidate();
        panelParams.repaint();
        ultimo = null;
        btnCsv.setEnabled(false);
        tabla.setModel(new DefaultTableModel());
        lblEstado.setText("Seleccione los parámetros y presione Ejecutar.");
    }

    private Object[] leerParametros() {
        ConsultaDef c = actual();
        Object[] valores = new Object[c.params().size()];
        for (int i = 0; i < valores.length; i++) {
            ConsultaDef.Param p = c.params().get(i);
            String texto = campos.get(i).getText().trim();
            if (texto.isEmpty()) {
                throw new IllegalArgumentException("Complete el parámetro \"" + p.etiqueta() + "\".");
            }
            try {
                switch (p.tipo()) {
                    case ENTERO -> valores[i] = Integer.parseInt(texto);
                    case DECIMAL -> valores[i] = new BigDecimal(texto.replace(',', '.'));
                    case FECHA -> {
                        LocalDate f = Ui.fecha(texto);
                        valores[i] = Timestamp.valueOf("Hasta".equals(p.etiqueta()) ? f.atTime(23, 59, 59) : f.atStartOfDay());
                    }
                    default -> valores[i] = texto;
                }
            } catch (NumberFormatException | DateTimeParseException e) {
                throw new IllegalArgumentException("Valor inválido en \"" + p.etiqueta() + "\""
                        + (p.tipo() == ConsultaDef.Tipo.FECHA ? " (use dd/MM/aaaa)." : "."));
            }
        }
        return valores;
    }

    private void ejecutar(boolean plan) {
        try {
            Object[] params = leerParametros();
            ResultadoConsulta r = plan ? dao.explicar(actual().sql(), params) : dao.ejecutar(actual().sql(), params);
            if (plan) {
                mostrarPlan(r);
                return;
            }
            ultimo = r;
            DefaultTableModel m = new DefaultTableModel(r.columnas().toArray(), 0) {
                @Override
                public boolean isCellEditable(int f, int c) {
                    return false;
                }
            };
            for (Object[] fila : r.filas()) {
                m.addRow(fila);
            }
            tabla.setModel(m);
            ajustarColumnas();
            btnCsv.setEnabled(!r.filas().isEmpty());
            lblEstado.setText("Filas: " + r.filas().size() + "   |   Tiempo: " + r.milisegundos() + " ms");
        } catch (IllegalArgumentException e) {
            Ui.aviso(this, e.getMessage());
        } catch (Exception e) {
            Ui.error(this, "No se pudo ejecutar la consulta", e);
        }
    }

    private void ajustarColumnas() {
        DefaultTableCellRenderer derecha = new DefaultTableCellRenderer();
        derecha.setHorizontalAlignment(SwingConstants.RIGHT);
        FontMetrics fm = tabla.getFontMetrics(tabla.getFont());
        for (int c = 0; c < tabla.getColumnCount(); c++) {
            int ancho = fm.stringWidth(tabla.getColumnName(c)) + 30;
            int limite = Math.min(tabla.getRowCount(), 60);
            for (int f = 0; f < limite; f++) {
                Object v = tabla.getValueAt(f, c);
                if (v != null) {
                    ancho = Math.max(ancho, fm.stringWidth(v.toString()) + 20);
                }
            }
            tabla.getColumnModel().getColumn(c).setPreferredWidth(Math.min(ancho, 380));
            if (tabla.getRowCount() > 0 && tabla.getValueAt(0, c) instanceof Number) {
                tabla.getColumnModel().getColumn(c).setCellRenderer(derecha);
            }
        }
    }

    private void mostrarPlan(ResultadoConsulta r) {
        DefaultTableModel m = new DefaultTableModel(r.columnas().toArray(), 0);
        for (Object[] fila : r.filas()) {
            m.addRow(fila);
        }
        JTable t = new JTable(m);
        t.setEnabled(false);
        t.setRowHeight(22);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        JTextArea sql = new JTextArea(actual().sql().strip());
        sql.setEditable(false);
        sql.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane sp = new JScrollPane(sql);
        sp.setPreferredSize(new Dimension(900, 190));
        JScrollPane st = new JScrollPane(t);
        st.setPreferredSize(new Dimension(900, 140));
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.add(sp, BorderLayout.CENTER);
        p.add(st, BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, p, "Plan de ejecución - " + actual().codigo(), JOptionPane.PLAIN_MESSAGE);
    }

    private void exportar() {
        if (ultimo == null) {
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(actual().codigo().toLowerCase(Locale.ROOT) + ".csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            f = new File(f.getParentFile(), f.getName() + ".csv");
        }
        try {
            Csv.exportar(f.toPath(), ultimo.columnas(), ultimo.filas());
            logDAO.registrar(usuario.getIdPersona(), "EXPORTAR_CSV", "consulta",
                    "Consulta " + actual().codigo() + " exportada (" + ultimo.filas().size() + " filas)");
            Ui.aviso(this, "Archivo generado:\n" + f.getAbsolutePath());
        } catch (Exception e) {
            Ui.error(this, "No se pudo exportar el archivo", e);
        }
    }
}
