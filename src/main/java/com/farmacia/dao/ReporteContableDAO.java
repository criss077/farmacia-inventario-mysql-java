package com.farmacia.dao;

import com.farmacia.modelo.ResultadoConsulta;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReporteContableDAO {

    private static final String ALCANCE = "g.anio = ? AND (? = 0 OR g.id_sucursal = ?)";
    private final ConsultaDAO dao = new ConsultaDAO();

    public ResultadoConsulta libroDiario(int anio, int idSucursal, LocalDate desde, LocalDate hasta) throws SQLException {
        return dao.ejecutar("SELECT a.id_asiento AS asiento, a.fecha, s.nombre AS sucursal, a.tipo, a.glosa, "
                + "c.codigo, c.nombre AS cuenta, d.debe, d.haber "
                + "FROM asiento a INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion "
                + "INNER JOIN sucursal s ON s.id_sucursal = g.id_sucursal "
                + "INNER JOIN asiento_detalle d ON d.id_asiento = a.id_asiento "
                + "INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta "
                + "WHERE a.estado = 'REGISTRADO' AND " + ALCANCE + " AND a.fecha BETWEEN ? AND ? "
                + "ORDER BY a.fecha, a.id_asiento, d.id_detalle", anio, idSucursal, idSucursal, desde, hasta);
    }

    public ResultadoConsulta libroMayor(int anio, int idSucursal, LocalDate desde, LocalDate hasta, int idCuenta)
            throws SQLException {
        ResultadoConsulta r = dao.ejecutar("SELECT c.codigo, c.nombre AS cuenta, a.fecha, a.id_asiento AS asiento, a.glosa, "
                + "d.debe, d.haber, c.tipo "
                + "FROM asiento_detalle d INNER JOIN asiento a ON a.id_asiento = d.id_asiento "
                + "INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta "
                + "WHERE a.estado = 'REGISTRADO' AND " + ALCANCE + " AND a.fecha BETWEEN ? AND ? AND (? = 0 OR c.id_cuenta = ?) "
                + "ORDER BY c.codigo, a.fecha, a.id_asiento, d.id_detalle",
                anio, idSucursal, idSucursal, desde, hasta, idCuenta, idCuenta);
        List<Object[]> filas = new ArrayList<>();
        String actual = "";
        BigDecimal saldo = BigDecimal.ZERO;
        for (Object[] f : r.filas()) {
            String codigo = (String) f[0];
            if (!codigo.equals(actual)) {
                actual = codigo;
                saldo = BigDecimal.ZERO;
            }
            boolean deudora = "ACTIVO".equals(f[7]) || "EGRESOS".equals(f[7]) || "ORDEN".equals(f[7]);
            BigDecimal debe = (BigDecimal) f[5];
            BigDecimal haber = (BigDecimal) f[6];
            saldo = deudora ? saldo.add(debe).subtract(haber) : saldo.add(haber).subtract(debe);
            filas.add(new Object[]{f[0], f[1], f[2], f[3], f[4], debe, haber, saldo});
        }
        return new ResultadoConsulta(List.of("codigo", "cuenta", "fecha", "asiento", "glosa", "debe", "haber", "saldo"),
                filas, r.milisegundos());
    }

    public ResultadoConsulta balanceComprobacion(int anio, int idSucursal) throws SQLException {
        ResultadoConsulta r = dao.ejecutar("SELECT c.codigo, c.nombre AS cuenta, SUM(d.debe) AS sumas_debe, "
                + "SUM(d.haber) AS sumas_haber, "
                + "CASE WHEN SUM(d.debe) > SUM(d.haber) THEN SUM(d.debe) - SUM(d.haber) ELSE 0 END AS saldo_deudor, "
                + "CASE WHEN SUM(d.haber) > SUM(d.debe) THEN SUM(d.haber) - SUM(d.debe) ELSE 0 END AS saldo_acreedor "
                + "FROM asiento_detalle d INNER JOIN asiento a ON a.id_asiento = d.id_asiento "
                + "INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta "
                + "WHERE a.estado = 'REGISTRADO' AND a.tipo <> 'CIERRE' AND " + ALCANCE + " "
                + "GROUP BY c.id_cuenta, c.codigo, c.nombre ORDER BY c.codigo", anio, idSucursal, idSucursal);
        List<Object[]> filas = new ArrayList<>(r.filas());
        BigDecimal[] t = new BigDecimal[4];
        for (int i = 0; i < 4; i++) {
            BigDecimal s = BigDecimal.ZERO;
            for (Object[] f : r.filas()) {
                s = s.add((BigDecimal) f[i + 2]);
            }
            t[i] = s;
        }
        filas.add(new Object[]{"", "TOTALES", t[0], t[1], t[2], t[3]});
        return new ResultadoConsulta(r.columnas(), filas, r.milisegundos());
    }

    public ResultadoConsulta balanceGeneral(int anio, int idSucursal) throws SQLException {
        ResultadoConsulta r = dao.ejecutar("SELECT c.tipo, c.codigo, c.nombre AS cuenta, "
                + "CASE WHEN c.tipo = 'ACTIVO' THEN SUM(d.debe) - SUM(d.haber) ELSE SUM(d.haber) - SUM(d.debe) END AS saldo "
                + "FROM asiento_detalle d INNER JOIN asiento a ON a.id_asiento = d.id_asiento "
                + "INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta "
                + "WHERE a.estado = 'REGISTRADO' AND c.tipo IN ('ACTIVO','PASIVO','CAPITAL') AND " + ALCANCE + " "
                + "GROUP BY c.id_cuenta, c.tipo, c.codigo, c.nombre ORDER BY c.codigo", anio, idSucursal, idSucursal);
        ResultadoConsulta res = dao.ejecutar("SELECT COALESCE(SUM(d.haber) - SUM(d.debe), 0) FROM asiento_detalle d "
                + "INNER JOIN asiento a ON a.id_asiento = d.id_asiento INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion "
                + "INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta WHERE a.estado = 'REGISTRADO' "
                + "AND c.tipo IN ('INGRESOS','EGRESOS') AND " + ALCANCE, anio, idSucursal, idSucursal);
        BigDecimal resultado = (BigDecimal) res.filas().get(0)[0];
        List<Object[]> filas = new ArrayList<>();
        BigDecimal activo = BigDecimal.ZERO;
        BigDecimal pasivo = BigDecimal.ZERO;
        BigDecimal capital = BigDecimal.ZERO;
        for (String tipo : new String[]{"ACTIVO", "PASIVO", "CAPITAL"}) {
            for (Object[] f : r.filas()) {
                if (tipo.equals(f[0])) {
                    filas.add(f);
                    BigDecimal v = (BigDecimal) f[3];
                    if ("ACTIVO".equals(tipo)) {
                        activo = activo.add(v);
                    } else if ("PASIVO".equals(tipo)) {
                        pasivo = pasivo.add(v);
                    } else {
                        capital = capital.add(v);
                    }
                }
            }
            if ("CAPITAL".equals(tipo)) {
                filas.add(new Object[]{"CAPITAL", "", "Resultado del ejercicio (aún sin cerrar)", resultado});
            }
            BigDecimal total = "ACTIVO".equals(tipo) ? activo : "PASIVO".equals(tipo) ? pasivo : capital.add(resultado);
            filas.add(new Object[]{tipo, "", "TOTAL " + tipo, total});
        }
        filas.add(new Object[]{"", "", "TOTAL PASIVO + CAPITAL", pasivo.add(capital).add(resultado)});
        return new ResultadoConsulta(List.of("tipo", "codigo", "cuenta", "saldo"), filas, r.milisegundos());
    }

    public ResultadoConsulta estadoResultados(int anio, int idSucursal) throws SQLException {
        ResultadoConsulta r = dao.ejecutar("SELECT c.tipo, c.codigo, c.nombre AS cuenta, "
                + "CASE WHEN c.tipo = 'INGRESOS' THEN SUM(d.haber) - SUM(d.debe) ELSE SUM(d.debe) - SUM(d.haber) END AS importe "
                + "FROM asiento_detalle d INNER JOIN asiento a ON a.id_asiento = d.id_asiento "
                + "INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta "
                + "WHERE a.estado = 'REGISTRADO' AND a.tipo <> 'CIERRE' AND c.tipo IN ('INGRESOS','EGRESOS') AND " + ALCANCE + " "
                + "GROUP BY c.id_cuenta, c.tipo, c.codigo, c.nombre ORDER BY c.codigo", anio, idSucursal, idSucursal);
        List<Object[]> filas = new ArrayList<>();
        BigDecimal ingresos = BigDecimal.ZERO;
        BigDecimal egresos = BigDecimal.ZERO;
        for (String tipo : new String[]{"INGRESOS", "EGRESOS"}) {
            for (Object[] f : r.filas()) {
                if (tipo.equals(f[0])) {
                    filas.add(f);
                    if ("INGRESOS".equals(tipo)) {
                        ingresos = ingresos.add((BigDecimal) f[3]);
                    } else {
                        egresos = egresos.add((BigDecimal) f[3]);
                    }
                }
            }
            filas.add(new Object[]{tipo, "", "TOTAL " + tipo, "INGRESOS".equals(tipo) ? ingresos : egresos});
        }
        filas.add(new Object[]{"", "", "RESULTADO DE LA GESTIÓN", ingresos.subtract(egresos)});
        return new ResultadoConsulta(List.of("tipo", "codigo", "cuenta", "importe"), filas, r.milisegundos());
    }

    public ResultadoConsulta ejecucionPresupuestaria(int anio, int idSucursal) throws SQLException {
        ResultadoConsulta r = dao.ejecutar("SELECT s.nombre AS sucursal, cc.nombre AS centro_costo, og.nombre AS objeto_gasto, "
                + "p.monto_asignado, "
                + "COALESCE((SELECT SUM(m.monto) FROM presupuesto_modificacion m WHERE m.id_presupuesto = p.id_presupuesto), 0) AS modificaciones, "
                + "COALESCE((SELECT SUM(d.debe) FROM asiento a INNER JOIN asiento_detalle d ON d.id_asiento = a.id_asiento "
                + "WHERE a.id_gestion = p.id_gestion AND a.id_centro = p.id_centro AND a.id_objeto = p.id_objeto "
                + "AND a.tipo = 'EGRESO' AND a.estado = 'REGISTRADO'), 0) AS ejecutado "
                + "FROM presupuesto p INNER JOIN gestion_contable g ON g.id_gestion = p.id_gestion "
                + "INNER JOIN sucursal s ON s.id_sucursal = g.id_sucursal INNER JOIN centro_costo cc ON cc.id_centro = p.id_centro "
                + "INNER JOIN objeto_gasto og ON og.id_objeto = p.id_objeto WHERE " + ALCANCE
                + " ORDER BY s.nombre, cc.nombre, og.nombre", anio, idSucursal, idSucursal);
        List<Object[]> filas = new ArrayList<>();
        BigDecimal ta = BigDecimal.ZERO;
        BigDecimal tm = BigDecimal.ZERO;
        BigDecimal te = BigDecimal.ZERO;
        for (Object[] f : r.filas()) {
            BigDecimal a = (BigDecimal) f[3];
            BigDecimal m = (BigDecimal) f[4];
            BigDecimal e = (BigDecimal) f[5];
            filas.add(new Object[]{f[0], f[1], f[2], a, m, a.add(m), e, a.add(m).subtract(e), pct(e, a.add(m))});
            ta = ta.add(a);
            tm = tm.add(m);
            te = te.add(e);
        }
        filas.add(new Object[]{"", "", "TOTAL", ta, tm, ta.add(tm), te, ta.add(tm).subtract(te), pct(te, ta.add(tm))});
        return new ResultadoConsulta(List.of("sucursal", "centro_costo", "objeto_gasto", "asignado", "modificaciones",
                "vigente", "ejecutado", "saldo", "porcentaje"), filas, r.milisegundos());
    }

    private static BigDecimal pct(BigDecimal e, BigDecimal v) {
        return v.signum() == 0 ? BigDecimal.ZERO : e.multiply(BigDecimal.valueOf(100)).divide(v, 1, java.math.RoundingMode.HALF_UP);
    }
}
