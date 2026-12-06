package com.farmacia.vista;

import com.farmacia.dao.ConsultaDAO;
import com.farmacia.dao.LogDAO;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.ResultadoConsulta;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Csv;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.sql.Timestamp;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class AuditoriaPanel extends JPanel {

    private final Usuario usuario;
    private final ConsultaDAO dao = new ConsultaDAO();
    private final LogDAO logDAO = new LogDAO();
    private final JTextField txtDesde = new JTextField(9);
    private final JTextField txtHasta = new JTextField(9);
    private final JTextField txtTexto = new JTextField(16);
    private final JComboBox<ItemCatalogo> cmbUsuario = new JComboBox<>();
    private final JComboBox<String> cmbAccion = new JComboBox<>();
    private final JTable tabla = new JTable();
    private final JLabel lblTotal = new JLabel(" ");
    private final JButton btnCsv = new JButton("Exportar CSV");
    private ResultadoConsulta ultimo;

    public AuditoriaPanel(Usuario usuario) {
        this.usuario = usuario;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        cargarCombos();

        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.addActionListener(e -> {
            txtDesde.setText("");
            txtHasta.setText("");
            txtTexto.setText("");
            cmbUsuario.setSelectedIndex(0);
            cmbAccion.setSelectedIndex(0);
            buscar();
        });
        btnCsv.addActionListener(e -> exportar());
        txtTexto.addActionListener(e -> buscar());

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtros.add(new JLabel("Desde:"));
        filtros.add(txtDesde);
        filtros.add(new JLabel("Hasta:"));
        filtros.add(txtHasta);
        filtros.add(new JLabel("Usuario:"));
        filtros.add(cmbUsuario);
        filtros.add(new JLabel("Acción:"));
        filtros.add(cmbAccion);
        filtros.add(new JLabel("Detalle:"));
        filtros.add(txtTexto);
        filtros.add(btnBuscar);
        filtros.add(btnLimpiar);

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ui.titulo("Bitácora de auditoría"), BorderLayout.NORTH);
        norte.add(filtros, BorderLayout.CENTER);
        JLabel formato = new JLabel("  Fechas en formato dd/MM/aaaa (opcional)");
        formato.setForeground(Color.DARK_GRAY);
        norte.add(formato, BorderLayout.SOUTH);

        tabla.setRowHeight(24);
        tabla.setAutoCreateRowSorter(true);
        tabla.getTableHeader().setReorderingAllowed(false);

        JPanel pie = new JPanel(new BorderLayout());
        pie.add(lblTotal, BorderLayout.WEST);
        pie.add(btnCsv, BorderLayout.EAST);

        add(norte, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);
        buscar();
    }

    private void cargarCombos() {
        try {
            cmbUsuario.addItem(new ItemCatalogo(0, "Todos los usuarios"));
            ResultadoConsulta u = dao.ejecutar("SELECT u.id_persona, CONCAT(p.nombres, ' ', p.apellidos, ' (', u.username, ')') "
                    + "FROM usuario u INNER JOIN persona p ON p.id_persona = u.id_persona ORDER BY p.apellidos, p.nombres");
            for (Object[] f : u.filas()) {
                cmbUsuario.addItem(new ItemCatalogo(((Number) f[0]).intValue(), (String) f[1]));
            }
            cmbAccion.addItem("Todas las acciones");
            ResultadoConsulta a = dao.ejecutar("SELECT DISTINCT accion FROM log_auditoria ORDER BY accion");
            for (Object[] f : a.filas()) {
                cmbAccion.addItem((String) f[0]);
            }
        } catch (Exception e) {
            Ui.error(this, "No se pudieron cargar los filtros", e);
        }
    }

    private void buscar() {
        try {
            StringBuilder sql = new StringBuilder(
                    "SELECT lg.id_log AS id, DATE_FORMAT(lg.fecha_hora, '%d/%m/%Y %H:%i:%s') AS fecha_hora, "
                    + "COALESCE(u.username, '(sin usuario)') AS usuario, lg.accion, lg.tabla_afectada AS tabla, lg.detalle "
                    + "FROM log_auditoria lg LEFT JOIN usuario u ON u.id_persona = lg.id_usuario WHERE 1 = 1 ");
            List<Object> params = new ArrayList<>();
            if (!txtDesde.getText().isBlank()) {
                sql.append("AND lg.fecha_hora >= ? ");
                params.add(Timestamp.valueOf(Ui.fecha(txtDesde.getText()).atStartOfDay()));
            }
            if (!txtHasta.getText().isBlank()) {
                sql.append("AND lg.fecha_hora <= ? ");
                params.add(Timestamp.valueOf(Ui.fecha(txtHasta.getText()).atTime(23, 59, 59)));
            }
            ItemCatalogo us = (ItemCatalogo) cmbUsuario.getSelectedItem();
            if (us != null && us.getId() > 0) {
                sql.append("AND lg.id_usuario = ? ");
                params.add(us.getId());
            }
            if (cmbAccion.getSelectedIndex() > 0) {
                sql.append("AND lg.accion = ? ");
                params.add(cmbAccion.getSelectedItem());
            }
            if (!txtTexto.getText().isBlank()) {
                sql.append("AND lg.detalle LIKE ? ");
                params.add("%" + txtTexto.getText().trim() + "%");
            }
            sql.append("ORDER BY lg.fecha_hora DESC, lg.id_log DESC LIMIT 1000");
            ultimo = dao.ejecutar(sql.toString(), params.toArray());
            DefaultTableModel m = new DefaultTableModel(ultimo.columnas().toArray(), 0) {
                @Override
                public boolean isCellEditable(int f, int c) {
                    return false;
                }
            };
            ultimo.filas().forEach(m::addRow);
            tabla.setModel(m);
            Ui.anchos(tabla, 50, 150, 110, 170, 110, 520);
            lblTotal.setText("Registros mostrados: " + ultimo.filas().size() + " (máximo 1000)");
            btnCsv.setEnabled(!ultimo.filas().isEmpty());
        } catch (DateTimeParseException e) {
            Ui.aviso(this, "Fecha inválida. Use el formato dd/MM/aaaa.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo consultar la bitácora", e);
        }
    }

    private void exportar() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("auditoria.csv"));
        if (ultimo == null || fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".csv")) {
            f = new File(f.getParentFile(), f.getName() + ".csv");
        }
        try {
            Csv.exportar(f.toPath(), ultimo.columnas(), ultimo.filas());
            logDAO.registrar(usuario.getIdPersona(), "EXPORTAR_CSV", "log_auditoria",
                    "Bitácora exportada (" + ultimo.filas().size() + " registros)");
            Ui.aviso(this, "Archivo generado:\n" + f.getAbsolutePath());
        } catch (Exception e) {
            Ui.error(this, "No se pudo exportar el archivo", e);
        }
    }
}
