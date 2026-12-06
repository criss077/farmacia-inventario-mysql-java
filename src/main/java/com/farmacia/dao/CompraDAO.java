package com.farmacia.dao;

import com.farmacia.modelo.Compra;
import com.farmacia.modelo.DetalleLinea;
import com.farmacia.modelo.ItemCompra;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CompraDAO {

    public List<Compra> listar(LocalDate desde, LocalDate hasta, int idProveedor, String estado) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT co.id_compra, co.fecha, pr.razon_social, CONCAT(p.nombres, ' ', p.apellidos), co.total, co.estado "
                + "FROM compra co "
                + "INNER JOIN proveedor pr ON pr.id_proveedor = co.id_proveedor "
                + "INNER JOIN usuario u ON u.id_persona = co.id_usuario "
                + "INNER JOIN persona p ON p.id_persona = u.id_persona "
                + "WHERE co.fecha BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<>(List.of(desde, hasta));
        if (idProveedor > 0) {
            sql.append("AND co.id_proveedor = ? ");
            params.add(idProveedor);
        }
        if (!"TODOS".equals(estado)) {
            sql.append("AND co.estado = ? ");
            params.add(estado);
        }
        sql.append("ORDER BY co.fecha DESC, co.id_compra DESC");

        List<Compra> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            Sql.asignar(ps, params.toArray());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Compra(rs.getInt(1), rs.getDate(2).toLocalDate(), rs.getString(3),
                            rs.getString(4), rs.getBigDecimal(5), rs.getString(6)));
                }
            }
        }
        return lista;
    }

    public List<DetalleLinea> detalle(int idCompra) throws SQLException {
        String sql = "SELECT m.nombre_comercial, l.nro_lote, dc.cantidad, dc.precio_unitario "
                + "FROM detalle_compra dc "
                + "INNER JOIN lote l ON l.id_lote = dc.id_lote "
                + "INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento "
                + "WHERE dc.id_compra = ? ORDER BY m.nombre_comercial";
        List<DetalleLinea> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idCompra);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new DetalleLinea(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getBigDecimal(4)));
                }
            }
        }
        return lista;
    }

    public int registrar(int idProveedor, int idUsuario, List<ItemCompra> items)
            throws SQLException, NegocioException {
        if (items == null || items.isEmpty()) {
            throw new NegocioException("La compra no tiene productos");
        }
        return Tx.ejecutar(cn -> {
            if (Sql.entero(cn, "SELECT COUNT(*) FROM proveedor WHERE id_proveedor = ? AND estado = 'ACTIVO'",
                    idProveedor) == 0) {
                throw new NegocioException("El proveedor no existe o está inactivo");
            }
            int idCompra = Sql.insertar(cn,
                    "INSERT INTO compra (fecha, id_proveedor, id_usuario) VALUES (CURDATE(), ?, ?)",
                    idProveedor, idUsuario);
            BigDecimal total = BigDecimal.ZERO;
            Set<String> vistos = new HashSet<>();

            for (ItemCompra it : items) {
                if (it.cantidad() <= 0) {
                    throw new NegocioException("La cantidad de " + it.medicamento() + " debe ser mayor a cero");
                }
                if (it.precioUnitario().signum() < 0) {
                    throw new NegocioException("El precio de " + it.medicamento() + " no puede ser negativo");
                }
                if (!it.vencimiento().isAfter(LocalDate.now())) {
                    throw new NegocioException("El lote " + it.nroLote() + " ya está vencido o vence hoy");
                }
                if (Sql.entero(cn, "SELECT COUNT(*) FROM medicamento WHERE id_medicamento = ? AND estado = 'ACTIVO'",
                        it.idMedicamento()) == 0) {
                    throw new NegocioException(it.medicamento() + " está inactivo o no existe");
                }
                if (!vistos.add(it.idMedicamento() + "|" + it.nroLote())) {
                    throw new NegocioException("El lote " + it.nroLote() + " de " + it.medicamento()
                            + " aparece dos veces en la compra");
                }

                int idLote = 0;
                LocalDate vencExistente = null;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT id_lote, fecha_vencimiento FROM lote WHERE id_medicamento = ? AND nro_lote = ? FOR UPDATE")) {
                    ps.setInt(1, it.idMedicamento());
                    ps.setString(2, it.nroLote());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            idLote = rs.getInt(1);
                            vencExistente = rs.getDate(2).toLocalDate();
                        }
                    }
                }
                if (idLote == 0) {
                    idLote = Sql.insertar(cn,
                            "INSERT INTO lote (id_medicamento, nro_lote, fecha_vencimiento, stock_actual, estado) "
                            + "VALUES (?, ?, ?, 0, 'AGOTADO')",
                            it.idMedicamento(), it.nroLote(), it.vencimiento());
                } else if (!vencExistente.equals(it.vencimiento())) {
                    throw new NegocioException("El lote " + it.nroLote() + " ya existe con vencimiento "
                            + vencExistente + ". Verifique la fecha.");
                }

                Sql.actualizar(cn,
                        "INSERT INTO detalle_compra (id_compra, id_lote, cantidad, precio_unitario) VALUES (?, ?, ?, ?)",
                        idCompra, idLote, it.cantidad(), it.precioUnitario());
                Sql.actualizar(cn,
                        "UPDATE lote SET stock_actual = stock_actual + ?, estado = 'VIGENTE' WHERE id_lote = ?",
                        it.cantidad(), idLote);
                total = total.add(it.subtotal());
            }
            Sql.actualizar(cn, "UPDATE compra SET total = ? WHERE id_compra = ?", total, idCompra);
            ContabilidadDAO.asientoCompra(cn, idCompra, idUsuario, total);
            LogDAO.registrar(cn, idUsuario, "REGISTRAR_COMPRA", "compra",
                    "Compra #" + idCompra + " por Bs " + total.toPlainString());
            return idCompra;
        });
    }

    public void anular(int idCompra, int idUsuario) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> {
            String estado = Sql.texto(cn, "SELECT estado FROM compra WHERE id_compra = ? FOR UPDATE", idCompra);
            if (estado == null) {
                throw new NegocioException("La compra no existe");
            }
            if (!"REGISTRADA".equals(estado)) {
                throw new NegocioException("La compra ya está anulada");
            }
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT dc.id_lote, dc.cantidad, l.stock_actual, l.nro_lote FROM detalle_compra dc "
                    + "INNER JOIN lote l ON l.id_lote = dc.id_lote WHERE dc.id_compra = ? FOR UPDATE")) {
                ps.setInt(1, idCompra);
                List<int[]> lotes = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        if (rs.getInt(3) < rs.getInt(2)) {
                            throw new NegocioException("No se puede anular: del lote " + rs.getString(4)
                                    + " ya se vendió o ajustó stock (ingresaron " + rs.getInt(2)
                                    + ", quedan " + rs.getInt(3) + ")");
                        }
                        lotes.add(new int[]{rs.getInt(1), rs.getInt(2)});
                    }
                }
                for (int[] l : lotes) {
                    Sql.actualizar(cn, "UPDATE lote SET stock_actual = stock_actual - ? WHERE id_lote = ?", l[1], l[0]);
                    Sql.actualizar(cn, "UPDATE lote SET estado = 'AGOTADO' WHERE id_lote = ? AND stock_actual = 0 "
                            + "AND estado = 'VIGENTE'", l[0]);
                }
            }
            Sql.actualizar(cn, "UPDATE compra SET estado = 'ANULADA' WHERE id_compra = ?", idCompra);
            ContabilidadDAO.anularAsientoDeCompra(cn, idCompra);
            LogDAO.registrar(cn, idUsuario, "ANULAR_COMPRA", "compra", "Compra #" + idCompra + " anulada");
            return null;
        });
    }
}
