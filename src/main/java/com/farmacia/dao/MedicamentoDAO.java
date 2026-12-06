package com.farmacia.dao;

import com.farmacia.modelo.Medicamento;
import com.farmacia.util.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class MedicamentoDAO {

    private static final String BASE =
            "SELECT m.id_medicamento, m.codigo, m.nombre_comercial, m.principio_activo, m.presentacion, "
            + "m.precio_venta, m.stock_minimo, m.requiere_receta, m.estado, "
            + "m.id_categoria, c.nombre AS categoria, m.id_laboratorio, lab.nombre AS laboratorio, "
            + "COALESCE((SELECT SUM(l.stock_actual) FROM lote l "
            + "WHERE l.id_medicamento = m.id_medicamento AND l.estado = 'VIGENTE' "
            + "AND l.fecha_vencimiento >= CURDATE()), 0) AS stock_total "
            + "FROM medicamento m "
            + "INNER JOIN categoria c ON c.id_categoria = m.id_categoria "
            + "INNER JOIN laboratorio lab ON lab.id_laboratorio = m.id_laboratorio ";

    private static final String INSERTAR =
            "INSERT INTO medicamento (codigo, nombre_comercial, principio_activo, presentacion, "
            + "precio_venta, stock_minimo, requiere_receta, id_categoria, id_laboratorio) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String ACTUALIZAR =
            "UPDATE medicamento SET codigo = ?, nombre_comercial = ?, principio_activo = ?, presentacion = ?, "
            + "precio_venta = ?, stock_minimo = ?, requiere_receta = ?, id_categoria = ?, id_laboratorio = ? "
            + "WHERE id_medicamento = ?";

    public List<Medicamento> listar(String texto, int idCategoria, String estado) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (texto != null && !texto.isBlank()) {
            sql.append("AND (m.nombre_comercial LIKE ? OR m.codigo LIKE ? OR m.principio_activo LIKE ?) ");
            String like = "%" + texto.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (idCategoria > 0) {
            sql.append("AND m.id_categoria = ? ");
            params.add(idCategoria);
        }
        if (!"TODOS".equals(estado)) {
            sql.append("AND m.estado = ? ");
            params.add(estado);
        }
        sql.append("ORDER BY m.nombre_comercial");

        List<Medicamento> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public boolean existeCodigo(String codigo, int excluirId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM medicamento WHERE codigo = ? AND id_medicamento <> ?";
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            ps.setInt(2, excluirId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    public int insertar(Medicamento m) throws SQLException {
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            asignar(ps, m);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void actualizar(Medicamento m) throws SQLException {
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(ACTUALIZAR)) {
            asignar(ps, m);
            ps.setInt(10, m.getId());
            ps.executeUpdate();
        }
    }

    public void cambiarEstado(int id, String estado) throws SQLException {
        String sql = "UPDATE medicamento SET estado = ? WHERE id_medicamento = ?";
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private void asignar(PreparedStatement ps, Medicamento m) throws SQLException {
        ps.setString(1, m.getCodigo());
        ps.setString(2, m.getNombreComercial());
        ps.setString(3, m.getPrincipioActivo());
        ps.setString(4, m.getPresentacion());
        ps.setBigDecimal(5, m.getPrecioVenta());
        ps.setInt(6, m.getStockMinimo());
        ps.setBoolean(7, m.isRequiereReceta());
        ps.setInt(8, m.getIdCategoria());
        ps.setInt(9, m.getIdLaboratorio());
    }

    private Medicamento mapear(ResultSet rs) throws SQLException {
        Medicamento m = new Medicamento();
        m.setId(rs.getInt("id_medicamento"));
        m.setCodigo(rs.getString("codigo"));
        m.setNombreComercial(rs.getString("nombre_comercial"));
        m.setPrincipioActivo(rs.getString("principio_activo"));
        m.setPresentacion(rs.getString("presentacion"));
        m.setPrecioVenta(rs.getBigDecimal("precio_venta"));
        m.setStockMinimo(rs.getInt("stock_minimo"));
        m.setRequiereReceta(rs.getBoolean("requiere_receta"));
        m.setEstado(rs.getString("estado"));
        m.setIdCategoria(rs.getInt("id_categoria"));
        m.setCategoria(rs.getString("categoria"));
        m.setIdLaboratorio(rs.getInt("id_laboratorio"));
        m.setLaboratorio(rs.getString("laboratorio"));
        m.setStockTotal(rs.getInt("stock_total"));
        return m;
    }
}
