package com.farmacia.dao;

import com.farmacia.util.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public class LogDAO {

    private static final String INSERTAR =
            "INSERT INTO log_auditoria (id_usuario, accion, tabla_afectada, detalle) VALUES (?, ?, ?, ?)";

    public static void registrar(Connection cn, Integer idUsuario, String accion, String tabla, String detalle)
            throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(INSERTAR)) {
            if (idUsuario == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, idUsuario);
            }
            ps.setString(2, accion);
            ps.setString(3, tabla);
            ps.setString(4, detalle != null && detalle.length() > 500 ? detalle.substring(0, 500) : detalle);
            ps.executeUpdate();
        }
    }

    public void registrar(Integer idUsuario, String accion, String tabla, String detalle) {
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(INSERTAR)) {
            if (idUsuario == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, idUsuario);
            }
            ps.setString(2, accion);
            ps.setString(3, tabla);
            ps.setString(4, detalle);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("No se pudo registrar en la bitácora: " + e.getMessage());
        }
    }
}
