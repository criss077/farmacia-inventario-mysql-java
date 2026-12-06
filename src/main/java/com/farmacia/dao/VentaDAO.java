package com.farmacia.dao;

import com.farmacia.modelo.DetalleLinea;
import com.farmacia.modelo.ItemVenta;
import com.farmacia.modelo.Venta;
import com.farmacia.util.ConexionBD;
import com.farmacia.util.NegocioException;
import com.farmacia.util.Sql;
import com.farmacia.util.Tx;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class VentaDAO {

    private static final Set<String> METODOS = Set.of("EFECTIVO", "TARJETA", "QR", "TRANSFERENCIA");

    public List<Venta> listar(LocalDate desde, LocalDate hasta, String estado, String metodo) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT v.id_venta, v.fecha_hora, CONCAT(pu.nombres, ' ', pu.apellidos), "
                + "COALESCE(CONCAT(pc.nombres, ' ', pc.apellidos), 'Cliente anónimo'), v.metodo_pago, v.total, v.estado "
                + "FROM venta v "
                + "INNER JOIN usuario u ON u.id_persona = v.id_usuario "
                + "INNER JOIN persona pu ON pu.id_persona = u.id_persona "
                + "LEFT JOIN cliente c ON c.id_persona = v.id_cliente "
                + "LEFT JOIN persona pc ON pc.id_persona = c.id_persona "
                + "WHERE v.fecha_hora >= ? AND v.fecha_hora < DATE_ADD(?, INTERVAL 1 DAY) ");
        List<Object> params = new ArrayList<>(List.of(desde, hasta));
        if (!"TODOS".equals(estado)) {
            sql.append("AND v.estado = ? ");
            params.add(estado);
        }
        if (!"TODOS".equals(metodo)) {
            sql.append("AND v.metodo_pago = ? ");
            params.add(metodo);
        }
        sql.append("ORDER BY v.fecha_hora DESC, v.id_venta DESC");

        List<Venta> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            Sql.asignar(ps, params.toArray());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Venta(rs.getInt(1), rs.getTimestamp(2).toLocalDateTime(), rs.getString(3),
                            rs.getString(4), rs.getString(5), rs.getBigDecimal(6), rs.getString(7)));
                }
            }
        }
        return lista;
    }

    public List<DetalleLinea> detalle(int idVenta) throws SQLException {
        String sql = "SELECT m.nombre_comercial, l.nro_lote, dv.cantidad, dv.precio_unitario "
                + "FROM detalle_venta dv "
                + "INNER JOIN lote l ON l.id_lote = dv.id_lote "
                + "INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento "
                + "WHERE dv.id_venta = ? ORDER BY m.nombre_comercial, l.fecha_vencimiento";
        List<DetalleLinea> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idVenta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new DetalleLinea(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getBigDecimal(4)));
                }
            }
        }
        return lista;
    }

    public int registrar(int idUsuario, Integer idCliente, String metodo, List<ItemVenta> items)
            throws SQLException, NegocioException {
        if (items == null || items.isEmpty()) {
            throw new NegocioException("La venta no tiene productos");
        }
        if (!METODOS.contains(metodo)) {
            throw new NegocioException("Método de pago inválido");
        }
        Map<Integer, Integer> pedido = new LinkedHashMap<>();
        for (ItemVenta it : items) {
            if (it.cantidad() <= 0) {
                throw new NegocioException("La cantidad de " + it.medicamento() + " debe ser mayor a cero");
            }
            pedido.merge(it.idMedicamento(), it.cantidad(), Integer::sum);
        }

        return Tx.ejecutar(cn -> {
            if (idCliente != null && Sql.entero(cn,
                    "SELECT COUNT(*) FROM cliente WHERE id_persona = ? AND estado = 'ACTIVO'", idCliente) == 0) {
                throw new NegocioException("El cliente no existe o está inactivo");
            }
            int idVenta = Sql.insertar(cn,
                    "INSERT INTO venta (id_usuario, id_cliente, metodo_pago) VALUES (?, ?, ?)",
                    idUsuario, idCliente, metodo);
            BigDecimal total = BigDecimal.ZERO;

            for (Map.Entry<Integer, Integer> e : pedido.entrySet()) {
                int idMed = e.getKey();
                int cantidad = e.getValue();
                BigDecimal precio = null;
                String nombre = null;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT precio_venta, nombre_comercial FROM medicamento "
                        + "WHERE id_medicamento = ? AND estado = 'ACTIVO'")) {
                    ps.setInt(1, idMed);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new NegocioException("Un medicamento está inactivo o no existe");
                        }
                        precio = rs.getBigDecimal(1);
                        nombre = rs.getString(2);
                    }
                }

                List<int[]> lotes = new ArrayList<>();
                int disponible = 0;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT id_lote, stock_actual FROM lote WHERE id_medicamento = ? AND estado = 'VIGENTE' "
                        + "AND stock_actual > 0 AND fecha_vencimiento >= CURDATE() "
                        + "ORDER BY fecha_vencimiento, id_lote FOR UPDATE")) {
                    ps.setInt(1, idMed);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            lotes.add(new int[]{rs.getInt(1), rs.getInt(2)});
                            disponible += rs.getInt(2);
                        }
                    }
                }
                if (disponible < cantidad) {
                    throw new NegocioException("Stock insuficiente de " + nombre + ". Disponible: " + disponible
                            + ", solicitado: " + cantidad);
                }

                int restante = cantidad;
                for (int[] lote : lotes) {
                    if (restante == 0) {
                        break;
                    }
                    int tomar = Math.min(restante, lote[1]);
                    Sql.actualizar(cn,
                            "INSERT INTO detalle_venta (id_venta, id_lote, cantidad, precio_unitario) VALUES (?, ?, ?, ?)",
                            idVenta, lote[0], tomar, precio);
                    Sql.actualizar(cn, "UPDATE lote SET stock_actual = stock_actual - ? WHERE id_lote = ?",
                            tomar, lote[0]);
                    restante -= tomar;
                }
                Sql.actualizar(cn,
                        "UPDATE lote SET estado = 'AGOTADO' WHERE id_medicamento = ? AND stock_actual = 0 "
                        + "AND estado = 'VIGENTE'", idMed);
                total = total.add(precio.multiply(BigDecimal.valueOf(cantidad)));
            }
            Sql.actualizar(cn, "UPDATE venta SET total = ? WHERE id_venta = ?", total, idVenta);
            ContabilidadDAO.asientoVenta(cn, idVenta, idUsuario, metodo, total);
            LogDAO.registrar(cn, idUsuario, "REGISTRAR_VENTA", "venta",
                    "Venta #" + idVenta + " por Bs " + total.toPlainString());
            return idVenta;
        });
    }

    public void anular(int idVenta, int idUsuario) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> {
            String estado = Sql.texto(cn, "SELECT estado FROM venta WHERE id_venta = ? FOR UPDATE", idVenta);
            if (estado == null) {
                throw new NegocioException("La venta no existe");
            }
            if (!"COMPLETADA".equals(estado)) {
                throw new NegocioException("La venta ya está anulada");
            }
            List<int[]> lotes = new ArrayList<>();
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT id_lote, cantidad FROM detalle_venta WHERE id_venta = ?")) {
                ps.setInt(1, idVenta);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lotes.add(new int[]{rs.getInt(1), rs.getInt(2)});
                    }
                }
            }
            for (int[] l : lotes) {
                Sql.actualizar(cn, "UPDATE lote SET stock_actual = stock_actual + ? WHERE id_lote = ?", l[1], l[0]);
                Sql.actualizar(cn,
                        "UPDATE lote SET estado = CASE WHEN fecha_vencimiento >= CURDATE() THEN 'VIGENTE' "
                        + "ELSE 'VENCIDO' END WHERE id_lote = ? AND stock_actual > 0 AND estado <> 'INACTIVO'", l[0]);
            }
            Sql.actualizar(cn, "UPDATE venta SET estado = 'ANULADA' WHERE id_venta = ?", idVenta);
            ContabilidadDAO.anularAsientoDeVenta(cn, idVenta);
            LogDAO.registrar(cn, idUsuario, "ANULAR_VENTA", "venta", "Venta #" + idVenta + " anulada");
            return null;
        });
    }
}
