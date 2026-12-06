package com.farmacia.vista;

import com.farmacia.dao.ContabilidadDAO;
import com.farmacia.dao.ReporteContableDAO;
import com.farmacia.modelo.Contable.Cuenta;
import com.farmacia.modelo.Contable.Sucursal;
import com.farmacia.modelo.ResultadoConsulta;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Exportador;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.time.LocalDate;

public class InformesContablesPanel extends JPanel {

    private static final String[] INFORMES = {"Libro Diario", "Libro Mayor", "Balance de Comprobación", "Balance General",
            "Estado de Resultados", "Ejecución presupuestaria", "Historial de movimientos por cuenta"};
    private final Usuario usuario;
    private final ReporteContableDAO dao = new ReporteContableDAO();
    private final JComboBox<String> cmbInforme = new JComboBox<>(INFORMES);
    private final JTextField txtAnio = new JTextField(String.valueOf(LocalDate.now().getYear()), 5);
    private final JComboBox<Object> cmbSucursal = new JComboBox<>();
    private final JTextField txtDesde = new JTextField(8);
    private final JTextField txtHasta = new JTextField(8);
    private final JComboBox<Cuenta> cmbCuenta = new JComboBox<>();
    private final JTable tabla = new JTable();
    private final JLabel estado = new JLabel(" ");
    private ResultadoConsulta actual;

    public InformesContablesPanel(Usuario usuario) {
        this.usuario = usuario;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        add(Ui.titulo("Informes contables"), BorderLayout.NORTH);
        ContabilidadDAO c = new ContabilidadDAO();
        try {
            if (usuario.esMatriz()) {
                cmbSucursal.addItem("Consolidado");
            }
            for (Sucursal s : c.sucursalesVisibles(usuario)) {
                cmbSucursal.addItem(s);
            }
            for (Cuenta cu : c.cuentasMovimiento(null)) {
                cmbCuenta.addItem(cu);
            }
        } catch (Exception e) {
            Ui.error(this, "No se pudieron cargar los datos", e);
        }
        JButton generar = new JButton("Generar");
        generar.addActionListener(e -> generar());
        JButton pdf = new JButton("PDF");
        JButton xlsx = new JButton("Excel");
        JButton html = new JButton("HTML");
        pdf.addActionListener(e -> exportar("pdf"));
        xlsx.addActionListener(e -> exportar("xlsx"));
        html.addActionListener(e -> exportar("html"));
        JPanel f1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        f1.add(new JLabel("Informe:"));
        f1.add(cmbInforme);
        f1.add(new JLabel("Año:"));
        f1.add(txtAnio);
        f1.add(new JLabel("Sucursal:"));
        f1.add(cmbSucursal);
        JPanel f2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        f2.add(new JLabel("Desde (dd/MM/aaaa):"));
        f2.add(txtDesde);
        f2.add(new JLabel("Hasta:"));
        f2.add(txtHasta);
        f2.add(new JLabel("Cuenta (mayor e historial):"));
        f2.add(cmbCuenta);
        f2.add(generar);
        f2.add(pdf);
        f2.add(xlsx);
        f2.add(html);
        JPanel filtros = new JPanel(new GridLayout(2, 1));
        filtros.add(f1);
        filtros.add(f2);
        tabla.setRowHeight(22);
        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.add(filtros, BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla), BorderLayout.CENTER);
        centro.add(estado, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
    }

    private void generar() {
        try {
            int anio = Integer.parseInt(txtAnio.getText().trim());
            Object s = cmbSucursal.getSelectedItem();
            int suc = s instanceof Sucursal x ? x.id() : 0;
            LocalDate desde = txtDesde.getText().isBlank() ? LocalDate.of(anio, 1, 1) : Ui.fecha(txtDesde.getText().trim());
            LocalDate hasta = txtHasta.getText().isBlank() ? LocalDate.of(anio, 12, 31) : Ui.fecha(txtHasta.getText().trim());
            Cuenta cu = (Cuenta) cmbCuenta.getSelectedItem();
            actual = switch (cmbInforme.getSelectedIndex()) {
                case 0 -> dao.libroDiario(anio, suc, desde, hasta);
                case 1, 6 -> dao.libroMayor(anio, suc, desde, hasta, cu.id());
                case 2 -> dao.balanceComprobacion(anio, suc);
                case 3 -> dao.balanceGeneral(anio, suc);
                case 4 -> dao.estadoResultados(anio, suc);
                default -> dao.ejecucionPresupuestaria(anio, suc);
            };
            DefaultTableModel m = new DefaultTableModel(actual.columnas().toArray(), 0) {
                @Override
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
            for (Object[] fila : actual.filas()) {
                m.addRow(fila);
            }
            tabla.setModel(m);
            estado.setText(actual.filas().size() + " filas en " + actual.milisegundos() + " ms");
        } catch (NumberFormatException e) {
            Ui.aviso(this, "El año debe ser un número.");
        } catch (java.time.format.DateTimeParseException e) {
            Ui.aviso(this, "Las fechas deben tener el formato dd/MM/aaaa.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo generar el informe", e);
        }
    }

    private void exportar(String ext) {
        if (actual == null) {
            Ui.aviso(this, "Primero genere el informe.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File(cmbInforme.getSelectedItem().toString().replace(' ', '_') + "." + ext));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                Exportador.exportar(Path.of(fc.getSelectedFile().getAbsolutePath()), (String) cmbInforme.getSelectedItem(),
                        "Gestión " + txtAnio.getText() + " | " + cmbSucursal.getSelectedItem(), actual.columnas(), actual.filas());
                Ui.aviso(this, "Archivo guardado.");
            } catch (Exception e) {
                Ui.error(this, "No se pudo exportar", e);
            }
        }
    }
}
