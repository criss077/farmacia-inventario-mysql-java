package com.farmacia.dao;

import com.farmacia.modelo.ClienteInfo;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.util.ConexionBD;
import com.farmacia.util.NegocioException;
import com.farmacia.util.Sql;
import com.farmacia.util.Tx;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClienteDAO {

    private static final String BASE =
            "SELECT p.id_persona, p.ci, p.nombres, p.apellidos, p.telefono, p.correo, p.direccion, "
            + "c.tipo_cliente, c.estado FROM cliente c INNER JOIN persona p ON p.id_persona = c.id_persona WHERE 1 = 1 ";

    public List<ClienteInfo> listar(String texto, String estado, String tipo) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE);
        List<Object> params = new ArrayList<>();
        if (texto != null && !texto.isBlank()) {
            sql.append("AND (p.ci LIKE ? OR p.nombres LIKE ? OR p.apellidos LIKE ?) ");
            String like = "%" + texto.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (!"TODOS".equals(estado)) {
            sql.append("AND c.estado = ? ");
            params.add(estado);
        }
        if (!"TODOS".equals(tipo)) {
            sql.append("AND c.tipo_cliente = ? ");
            params.add(tipo);
        }
        sql.append("ORDER BY p.apellidos, p.nombres");

        List<ClienteInfo> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            Sql.asignar(ps, params.toArray());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new ClienteInfo(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)));
                }
            }
        }
        return lista;
    }

    public List<ItemCatalogo> activos() throws SQLException {
        String sql = "SELECT p.id_persona, CONCAT(p.nombres, ' ', p.apellidos, ' (', p.ci, ')') "
                + "FROM cliente c INNER JOIN persona p ON p.id_persona = c.id_persona "
                + "WHERE c.estado = 'ACTIVO' ORDER BY p.apellidos, p.nombres";
        List<ItemCatalogo> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ItemCatalogo(rs.getInt(1), rs.getString(2)));
            }
        }
        return lista;
    }

    public ClienteInfo buscarPersonaPorCi(String ci) throws SQLException {
        String sql = "SELECT id_persona, ci, nombres, apellidos, telefono, correo, direccion FROM persona WHERE ci = ?";
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, ci);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new ClienteInfo(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getString(6), rs.getString(7), "GENERAL", "ACTIVO");
                }
                return null;
            }
        }
    }

    public int insertar(ClienteInfo c) throws SQLException, NegocioException {
        return Tx.ejecutar(cn -> {
            int idPersona = Sql.entero(cn, "SELECT id_persona FROM persona WHERE ci = ?", c.ci());
            if (idPersona == 0) {
                idPersona = Sql.insertar(cn,
                        "INSERT INTO persona (ci, nombres, apellidos, telefono, correo, direccion) VALUES (?, ?, ?, ?, ?, ?)",
                        c.ci(), c.nombres(), c.apellidos(), c.telefono(), c.correo(), c.direccion());
            } else if (Sql.entero(cn, "SELECT COUNT(*) FROM cliente WHERE id_persona = ?", idPersona) > 0) {
                throw new NegocioException("La persona con CI " + c.ci() + " ya está registrada como cliente");
            }
            Sql.actualizar(cn, "INSERT INTO cliente (id_persona, tipo_cliente) VALUES (?, ?)", idPersona, c.tipo());
            return idPersona;
        });
    }

    public void actualizar(ClienteInfo c) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> {
            if (Sql.entero(cn, "SELECT COUNT(*) FROM persona WHERE ci = ? AND id_persona <> ?", c.ci(), c.id()) > 0) {
                throw new NegocioException("Ya existe otra persona con el CI " + c.ci());
            }
            Sql.actualizar(cn,
                    "UPDATE persona SET ci = ?, nombres = ?, apellidos = ?, telefono = ?, correo = ?, direccion = ? "
                    + "WHERE id_persona = ?",
                    c.ci(), c.nombres(), c.apellidos(), c.telefono(), c.correo(), c.direccion(), c.id());
            Sql.actualizar(cn, "UPDATE cliente SET tipo_cliente = ? WHERE id_persona = ?", c.tipo(), c.id());
            return null;
        });
    }

    public void cambiarEstado(int id, String estado) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> Sql.actualizar(cn, "UPDATE cliente SET estado = ? WHERE id_persona = ?", estado, id));
    }
}
