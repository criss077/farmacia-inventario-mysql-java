package com.farmacia.dao;

import com.farmacia.modelo.Proveedor;
import com.farmacia.util.ConexionBD;
import com.farmacia.util.NegocioException;
import com.farmacia.util.Sql;
import com.farmacia.util.Tx;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProveedorDAO {

    public List<Proveedor> listar(String texto, String estado) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id_proveedor, razon_social, correo, direccion, estado FROM proveedor WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (texto != null && !texto.isBlank()) {
            sql.append("AND (razon_social LIKE ? OR correo LIKE ?) ");
            String like = "%" + texto.trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (!"TODOS".equals(estado)) {
            sql.append("AND estado = ? ");
            params.add(estado);
        }
        sql.append("ORDER BY razon_social");

        try (Connection cn = ConexionBD.obtener()) {
            Map<Integer, List<String>> telefonos = new HashMap<>();
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT id_proveedor, telefono FROM proveedor_telefono ORDER BY telefono");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    telefonos.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>()).add(rs.getString(2));
                }
            }
            List<Proveedor> lista = new ArrayList<>();
            try (PreparedStatement ps = cn.prepareStatement(sql.toString())) {
                Sql.asignar(ps, params.toArray());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int id = rs.getInt(1);
                        lista.add(new Proveedor(id, rs.getString(2), rs.getString(3), rs.getString(4),
                                rs.getString(5), telefonos.getOrDefault(id, List.of())));
                    }
                }
            }
            return lista;
        }
    }

    public boolean existeRazon(String razon, int excluirId) throws SQLException {
        try (Connection cn = ConexionBD.obtener()) {
            return Sql.entero(cn, "SELECT COUNT(*) FROM proveedor WHERE razon_social = ? AND id_proveedor <> ?",
                    razon, excluirId) > 0;
        }
    }

    public int insertar(Proveedor p) throws SQLException, NegocioException {
        return Tx.ejecutar(cn -> {
            int id = Sql.insertar(cn,
                    "INSERT INTO proveedor (razon_social, correo, direccion) VALUES (?, ?, ?)",
                    p.razonSocial(), p.correo(), p.direccion());
            guardarTelefonos(cn, id, p.telefonos());
            return id;
        });
    }

    public void actualizar(Proveedor p) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> {
            Sql.actualizar(cn, "UPDATE proveedor SET razon_social = ?, correo = ?, direccion = ? WHERE id_proveedor = ?",
                    p.razonSocial(), p.correo(), p.direccion(), p.id());
            Sql.actualizar(cn, "DELETE FROM proveedor_telefono WHERE id_proveedor = ?", p.id());
            guardarTelefonos(cn, p.id(), p.telefonos());
            return null;
        });
    }

    public void cambiarEstado(int id, String estado) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> Sql.actualizar(cn, "UPDATE proveedor SET estado = ? WHERE id_proveedor = ?", estado, id));
    }

    private void guardarTelefonos(Connection cn, int id, List<String> telefonos) throws SQLException {
        for (String t : telefonos) {
            Sql.actualizar(cn, "INSERT INTO proveedor_telefono (id_proveedor, telefono) VALUES (?, ?)", id, t);
        }
    }
}
