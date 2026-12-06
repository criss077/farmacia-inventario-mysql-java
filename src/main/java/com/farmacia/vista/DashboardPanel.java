package com.farmacia.vista;

import com.farmacia.dao.ConsultaDAO;
import com.farmacia.modelo.ResultadoConsulta;
import com.farmacia.util.Tema;
import com.farmacia.util.Ui;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.AxisLocation;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.labels.ItemLabelAnchor;
import org.jfree.chart.labels.ItemLabelPosition;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.ui.TextAnchor;

import javax.swing.*;
import java.awt.*;
import java.text.DecimalFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@SuppressWarnings({"rawtypes", "unchecked"})
public class DashboardPanel extends JPanel {

    private static final Color[] PALETA = {
        new Color(0x2E75B6), new Color(0xE67E22), new Color(0x27AE60), new Color(0xC0392B),
        new Color(0x8E44AD), new Color(0x16A085), new Color(0xF1C40F), new Color(0x7F8C8D),
        new Color(0xD81B60), new Color(0x5D4037)
    };

    private static final String SQL_CATEGORIAS =
            "SELECT c.nombre, COUNT(*) FROM medicamento m INNER JOIN categoria c ON c.id_categoria = m.id_categoria "
            + "WHERE m.estado = 'ACTIVO' GROUP BY c.nombre ORDER BY COUNT(*) DESC";
    private static final String SQL_PROVEEDORES =
            "SELECT pr.razon_social, SUM(co.total) FROM compra co INNER JOIN proveedor pr ON pr.id_proveedor = co.id_proveedor "
            + "WHERE co.estado = 'REGISTRADA' GROUP BY pr.razon_social ORDER BY SUM(co.total) DESC";
    private static final String SQL_RANGOS =
            "SELECT ELT(t.orden, 'Sin stock', '1 a 20', '21 a 50', '51 a 100', 'Más de 100'), COUNT(*) FROM ("
            + "SELECT CASE WHEN s.stock_total = 0 THEN 1 WHEN s.stock_total <= 20 THEN 2 WHEN s.stock_total <= 50 THEN 3 "
            + "WHEN s.stock_total <= 100 THEN 4 ELSE 5 END AS orden FROM v_stock_medicamento s WHERE s.estado = 'ACTIVO') t "
            + "GROUP BY t.orden ORDER BY t.orden";
    private static final String SQL_TOP =
            "SELECT m.nombre_comercial, SUM(dv.cantidad) FROM detalle_venta dv INNER JOIN venta v ON v.id_venta = dv.id_venta "
            + "INNER JOIN lote l ON l.id_lote = dv.id_lote INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento "
            + "WHERE v.estado = 'COMPLETADA' GROUP BY m.id_medicamento, m.nombre_comercial ORDER BY SUM(dv.cantidad) DESC LIMIT 10";
    private static final String SQL_MESES =
            "SELECT DATE_FORMAT(v.fecha_hora, '%m/%y'), SUM(v.total) FROM venta v WHERE v.estado = 'COMPLETADA' "
            + "GROUP BY DATE_FORMAT(v.fecha_hora, '%m/%y') ORDER BY MIN(v.fecha_hora)";
    private static final String SQL_KPI =
            "SELECT (SELECT COUNT(*) FROM medicamento WHERE estado = 'ACTIVO'), "
            + "(SELECT COUNT(*) FROM proveedor WHERE estado = 'ACTIVO'), "
            + "(SELECT COUNT(*) FROM cliente WHERE estado = 'ACTIVO'), "
            + "(SELECT COUNT(*) FROM venta WHERE estado = 'COMPLETADA'), "
            + "(SELECT COALESCE(SUM(total), 0) FROM venta WHERE estado = 'COMPLETADA'), "
            + "(SELECT COALESCE(SUM(total), 0) FROM compra WHERE estado = 'REGISTRADA'), "
            + "(SELECT COUNT(*) FROM v_alerta_stock_bajo), "
            + "(SELECT COUNT(*) FROM lote WHERE fecha_vencimiento < CURDATE() AND stock_actual > 0)";

    private final ConsultaDAO dao = new ConsultaDAO();
    private final JPanel rejilla = new JPanel(new GridLayout(2, 2, 16, 16));
    private final JPanel kpis = new JPanel(new BorderLayout());
    private final JLabel lblActualizado = new JLabel(" ");
    private final Timer temporizador;

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JButton btnActualizar = new JButton("Actualizar");
        btnActualizar.addActionListener(e -> cargar());
        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ui.titulo("Panel principal"), BorderLayout.WEST);
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        derecha.add(lblActualizado);
        derecha.add(btnActualizar);
        norte.add(derecha, BorderLayout.EAST);
        add(norte, BorderLayout.NORTH);
        kpis.setOpaque(false);
        rejilla.setOpaque(false);
        setBackground(Tema.FONDO);
        JPanel centro = new JPanel(new BorderLayout(0, 16));
        centro.setOpaque(false);
        centro.add(kpis, BorderLayout.NORTH);
        centro.add(rejilla, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);

        cargar();
        temporizador = new Timer(60_000, e -> cargar());
        temporizador.start();
    }

    @Override
    public void removeNotify() {
        temporizador.stop();
        super.removeNotify();
    }

    private void cargar() {
        try {
            rejilla.removeAll();
            kpis.removeAll();
            kpis.add(panelKpi(dao.ejecutar(SQL_KPI)));
            kpis.revalidate();
            rejilla.add(panelVencimientos());
            rejilla.add(tarjeta("Ventas por mes (Bs)", barras(dao.ejecutar(SQL_MESES), "Bs", false, "#,##0")));
            rejilla.add(tarjeta("Medicamentos más vendidos (unidades)", barras(dao.ejecutar(SQL_TOP), "Unidades", true, "#,##0")));
            rejilla.add(tarjeta("Medicamentos activos por categoría", barras(dao.ejecutar(SQL_CATEGORIAS), "Medicamentos", true, "#,##0")));
            lblActualizado.setText("Actualizado: " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        } catch (Exception e) {
            Ui.error(this, "No se pudieron cargar los datos del dashboard", e);
        }
        rejilla.revalidate();
        rejilla.repaint();
    }

    private JPanel panelKpi(ResultadoConsulta r) {
        Object[] f = r.filas().get(0);
        String[] etiquetas = {"Ventas completadas", "Monto vendido (Bs)", "Monto comprado (Bs)", "Medicamentos activos",
            "Stock bajo", "Lotes vencidos con stock"};
        int[] pos = {3, 4, 5, 0, 6, 7};
        JPanel p = new JPanel(new GridLayout(1, etiquetas.length, 16, 0));
        p.setOpaque(false);
        DecimalFormat fmt = new DecimalFormat("#,##0.##", java.text.DecimalFormatSymbols.getInstance(Locale.US));
        for (int i = 0; i < etiquetas.length; i++) {
            double v = ((Number) f[pos[i]]).doubleValue();
            JLabel valor = new JLabel(fmt.format(v));
            valor.setFont(valor.getFont().deriveFont(Font.BOLD, 26f));
            valor.setForeground(i >= 4 && v > 0 ? Tema.PELIGRO : Tema.TEXTO);
            JLabel et = new JLabel(etiquetas[i]);
            et.setForeground(Tema.TEXTO_SUAVE);
            JPanel tarjeta = new JPanel(new GridLayout(2, 1, 0, 6));
            tarjeta.setBackground(Color.WHITE);
            tarjeta.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Tema.BORDE), BorderFactory.createEmptyBorder(16, 18, 16, 18)));
            tarjeta.add(et);
            tarjeta.add(valor);
            p.add(tarjeta);
        }
        return p;
    }

    private JPanel panelVencimientos() {
        ResultadoConsulta r;
        try {
            r = dao.ejecutar("SELECT nombre_comercial, nro_lote, fecha_vencimiento, dias_restantes FROM v_alerta_vencimiento "
                    + "ORDER BY dias_restantes LIMIT 12");
        } catch (Exception e) {
            return new JPanel();
        }
        javax.swing.table.DefaultTableModel m = new javax.swing.table.DefaultTableModel(
                new String[]{"Medicamento", "Lote", "Vence", "Días"}, 0) {
            @Override
            public boolean isCellEditable(int f, int c) {
                return false;
            }
        };
        for (Object[] f : r.filas()) {
            m.addRow(f);
        }
        JTable t = new JTable(m);
        t.setRowHeight(30);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Color.WHITE);
        return tarjeta("Lotes vencidos y por vencer (90 días)", sp);
    }

    private JPanel tarjeta(String titulo, JComponent contenido) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.BORDE), BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        JLabel tit = new JLabel(titulo);
        tit.setFont(tit.getFont().deriveFont(Font.BOLD, 15f));
        tit.setForeground(Tema.TEXTO);
        p.add(tit, BorderLayout.NORTH);
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }

    private ChartPanel barras(ResultadoConsulta r, String serie, boolean horizontal, String patron) {
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (Object[] f : r.filas()) {
            ds.addValue((Number) f[1], serie, (String) f[0]);
        }
        PlotOrientation orientacion = horizontal ? PlotOrientation.HORIZONTAL : PlotOrientation.VERTICAL;
        JFreeChart chart = ChartFactory.createBarChart(null, null, null, ds, orientacion, false, true, false);
        chart.setBackgroundPaint(Color.WHITE);
        chart.setBorderVisible(false);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setRangeGridlinePaint(new Color(0xE1E8EF));
        plot.setOutlineVisible(false);
        plot.setInsets(new org.jfree.ui.RectangleInsets(4, 4, 4, 12));
        plot.getRangeAxis().setStandardTickUnits(NumberAxis.createStandardTickUnits(Locale.US));
        plot.getRangeAxis().setUpperMargin(0.18);
        plot.getRangeAxis().setAxisLineVisible(false);
        plot.getRangeAxis().setTickLabelFont(new Font("SansSerif", Font.PLAIN, 11));
        plot.getRangeAxis().setTickLabelPaint(Tema.TEXTO_SUAVE);
        plot.getDomainAxis().setAxisLineVisible(false);
        plot.getDomainAxis().setTickMarksVisible(false);
        plot.getDomainAxis().setMaximumCategoryLabelWidthRatio(horizontal ? 0.5f : 1.0f);
        plot.getDomainAxis().setTickLabelFont(new Font("SansSerif", Font.PLAIN, 12));
        plot.getDomainAxis().setTickLabelPaint(Tema.TEXTO);
        BarRenderer renderer = new BarRenderer();
        renderer.setSeriesPaint(0, Tema.ACENTO);
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.06);
        renderer.setItemMargin(0.0);
        renderer.setSeriesItemLabelGenerator(0, new StandardCategoryItemLabelGenerator("{2}",
                new DecimalFormat(patron, java.text.DecimalFormatSymbols.getInstance(Locale.US))));
        renderer.setSeriesItemLabelsVisible(0, true);
        renderer.setSeriesItemLabelFont(0, new Font("SansSerif", Font.BOLD, 11));
        renderer.setSeriesPositiveItemLabelPosition(0, horizontal
                ? new ItemLabelPosition(ItemLabelAnchor.OUTSIDE3, TextAnchor.CENTER_LEFT)
                : new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER));
        plot.setRenderer(renderer);
        ChartPanel cp = new ChartPanel(chart);
        cp.setBorder(BorderFactory.createEmptyBorder());
        return cp;
    }
}
