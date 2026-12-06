package com.farmacia.vista;

import com.farmacia.dao.MonitoreoDAO;
import com.farmacia.modelo.ResultadoConsulta;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class MonitoreoPanel extends JPanel {

    private final MonitoreoDAO dao = new MonitoreoDAO();
    private final DefaultTableModel estado = new DefaultTableModel(new String[]{"Variable", "Valor"}, 0);
    private final JTable tablaEstado = new JTable(estado);
    private final JTable tablaTamano = new JTable();
    private final JTable tablaLentas = new JTable();
    private final JLabel lblActualizado = new JLabel(" ");
    private final JLabel lblLentas = new JLabel(" ");
    private final Timer temporizador;

    public MonitoreoPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JButton btn = new JButton("Actualizar");
        btn.addActionListener(e -> cargar());
        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ui.titulo("Monitoreo del servidor MySQL"), BorderLayout.WEST);
        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        der.add(lblActualizado);
        der.add(btn);
        norte.add(der, BorderLayout.EAST);

        tablaEstado.setRowHeight(22);
        tablaTamano.setRowHeight(22);
        tablaLentas.setRowHeight(22);
        JPanel izq = bloque("Variables de estado (SHOW GLOBAL STATUS)", new JScrollPane(tablaEstado));
        JPanel arriba = bloque("Tamaño de tablas de la base de datos", new JScrollPane(tablaTamano));
        JPanel abajo = new JPanel(new BorderLayout());
        abajo.add(lblLentas, BorderLayout.NORTH);
        abajo.add(new JScrollPane(tablaLentas), BorderLayout.CENTER);
        JPanel abajoMarco = bloque("Consultas más costosas (performance_schema)", abajo);
        JPanel der2 = new JPanel(new GridLayout(2, 1, 0, 8));
        der2.add(arriba);
        der2.add(abajoMarco);
        JPanel centro = new JPanel(new GridLayout(1, 2, 10, 0));
        centro.add(izq);
        centro.add(der2);

        add(norte, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        cargar();
        temporizador = new Timer(15_000, e -> cargar());
        temporizador.start();
    }

    @Override
    public void removeNotify() {
        temporizador.stop();
        super.removeNotify();
    }

    private JPanel bloque(String titulo, Component c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(titulo));
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    private void cargar() {
        try {
            estado.setRowCount(0);
            dao.filasEstado().forEach(f -> estado.addRow(f));
            tablaTamano.setModel(modelo(dao.tamanoTablas()));
            lblActualizado.setText("Actualizado: " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        } catch (Exception e) {
            Ui.error(this, "No se pudo consultar el estado del servidor", e);
            return;
        }
        try {
            tablaLentas.setModel(modelo(dao.consultasLentas()));
            lblLentas.setText(" ");
        } catch (Exception e) {
            tablaLentas.setModel(new DefaultTableModel());
            lblLentas.setText(" No disponible: el usuario de la aplicación no tiene acceso a performance_schema.");
        }
    }

    private DefaultTableModel modelo(ResultadoConsulta r) {
        DefaultTableModel m = new DefaultTableModel(r.columnas().toArray(), 0) {
            @Override
            public boolean isCellEditable(int f, int c) {
                return false;
            }
        };
        r.filas().forEach(m::addRow);
        return m;
    }
}
