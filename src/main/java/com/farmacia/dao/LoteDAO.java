package com.farmacia.dao;

import com.farmacia.modelo.LoteInfo;
import com.farmacia.modelo.ResumenBaja;
import com.farmacia.util.ConexionBD;
import com.farmacia.util.NegocioException;
import com.farmacia.util.Sql;
import com.farmacia.util.Tx;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LoteDAO {

    private static final String BASE =
            "SELECT l.id_lote, m.id_medicamento, m.codigo, m.nombre_comercial, l.nro_lote, l.fecha_vencimiento, "
            + "l.stock_actual, l.estado, DATEDIFF(l.fecha_vencimiento, CURDATE()) AS dias, m.precio_venta "
            + "FROM lote l INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento WHERE 1 = 1 ";

    public List<LoteInfo> listar(String texto, String estado, String alerta, boolean soloConStock) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE);
        List<Object> params = new ArrayList<>();
        if (texto != null && !texto.isBlank()) {
            sql.append("AND (m.nombre_comercial LIKE ? OR m.codigo LIKE ? OR l.nro_lote LIKE ?) ");
            String like = "%" + texto.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (!"TODOS".equals(estado)) {
            sql.append("AND l.estado = ? ");
            params.add(estado);
        }
        switch (alerta) {
            case "VENCIDOS" -> sql.append("AND l.fecha_vencimiento < CURDATE() ");
            case "30" -> sql.append("AND l.fecha_vencimiento BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 30 DAY) ");
            case "90" -> sql.append("AND l.fecha_vencimiento BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 90 DAY) ");
            default -> {
            }
        }
        if (soloConStock) {
            sql.append("AND l.stock_actual > 0 ");
        }
        sql.append("ORDER BY l.fecha_vencimiento, m.nombre_comercial");

        List<LoteInfo> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            Sql.asignar(ps, params.toArray());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new LoteInfo(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getDate(6).toLocalDate(), rs.getInt(7), rs.getString(8),
                            rs.getInt(9), rs.getBigDecimal(10)));
                }
            }
        }
        return lista;
    }

    public ResumenBaja resumenVencidos() throws SQLException {
        String sql = "SELECT COUNT(*), COALESCE(SUM(l.stock_actual), 0), "
                + "COALESCE(SUM(l.stock_actual * m.precio_venta), 0) "
                + "FROM lote l INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento "
                + "WHERE l.fecha_vencimiento < CURDATE() AND l.stock_actual > 0";
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new ResumenBaja(rs.getInt(1), rs.getInt(2), rs.getBigDecimal(3));
        }
    }

    public void ajustarStock(int idLote, int nuevoStock, int idUsuario, String motivo)
            throws SQLException, NegocioException {
        if (nuevoStock < 0) {
            throw new NegocioException("El stock no puede ser negativo");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new NegocioException("Debe indicar el motivo del ajuste");
        }
        Tx.ejecutar(cn -> {
            int actual;
            String nro;
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT stock_actual, nro_lote FROM lote WHERE id_lote = ? FOR UPDATE")) {
                ps.setInt(1, idLote);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new NegocioException("El lote no existe");
                    }
                    actual = rs.getInt(1);
                    nro = rs.getString(2);
                }
            }
            Sql.actualizar(cn,
                    "UPDATE lote SET stock_actual = ?, estado = CASE WHEN fecha_vencimiento < CURDATE() THEN 'VENCIDO' "
                    + "WHEN ? = 0 THEN 'AGOTADO' ELSE 'VIGENTE' END WHERE id_lote = ?",
                    nuevoStock, nuevoStock, idLote);
            LogDAO.registrar(cn, idUsuario, "AJUSTE_STOCK", "lote",
                    "Lote " + nro + ": stock " + actual + " -> " + nuevoStock + ". Motivo: " + motivo.trim());
            return null;
        });
    }

    public ResumenBaja darBajaVencidos(int idUsuario) throws SQLException, NegocioException {
        return Tx.ejecutar(cn -> {
            int lotes = 0;
            int unidades = 0;
            BigDecimal valor = BigDecimal.ZERO;
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT l.stock_actual, m.precio_venta FROM lote l "
                    + "INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento "
                    + "WHERE l.fecha_vencimiento < CURDATE() AND l.stock_actual > 0 FOR UPDATE");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lotes++;
                    unidades += rs.getInt(1);
                    valor = valor.add(rs.getBigDecimal(2).multiply(BigDecimal.valueOf(rs.getInt(1))));
                }
            }
            if (lotes == 0) {
                throw new NegocioException("No hay lotes vencidos con stock");
            }
            Sql.actualizar(cn,
                    "UPDATE lote SET stock_actual = 0, estado = 'VENCIDO' "
                    + "WHERE fecha_vencimiento < CURDATE() AND stock_actual > 0");
            LogDAO.registrar(cn, idUsuario, "BAJA_VENCIDOS", "lote",
                    lotes + " lote(s), " + unidades + " unidades, valor Bs " + valor.toPlainString());
            return new ResumenBaja(lotes, unidades, valor);
        });
    }
}
