package com.farmacia.dao;

import com.farmacia.modelo.Usuario;
import com.farmacia.modelo.UsuarioFila;
import com.farmacia.util.ConexionBD;
import com.farmacia.util.NegocioException;
import com.farmacia.util.Seguridad;
import com.farmacia.util.Sql;
import com.farmacia.util.Tx;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDAO {

    private static final String AUTENTICAR =
            "SELECT u.id_persona, u.username, u.password_hash, CONCAT(p.nombres, ' ', p.apellidos) AS nombre, "
            + "r.id_rol, r.nombre AS rol, u.id_sucursal, s.nombre AS sucursal, s.es_matriz "
            + "FROM usuario u "
            + "INNER JOIN persona p ON p.id_persona = u.id_persona "
            + "INNER JOIN rol r ON r.id_rol = u.id_rol "
            + "INNER JOIN sucursal s ON s.id_sucursal = u.id_sucursal "
            + "WHERE u.username = ? AND u.estado = 'ACTIVO'";

    private static final String LISTAR =
            "SELECT u.id_persona, u.username, p.ci, p.nombres, p.apellidos, p.telefono, p.correo, "
            + "r.id_rol, r.nombre AS rol, u.estado, u.id_sucursal "
            + "FROM usuario u "
            + "INNER JOIN persona p ON p.id_persona = u.id_persona "
            + "INNER JOIN rol r ON r.id_rol = u.id_rol "
            + "WHERE (p.nombres LIKE ? OR p.apellidos LIKE ? OR u.username LIKE ? OR p.ci LIKE ?) "
            + "AND (? = 0 OR u.id_rol = ?) "
            + "AND (? = 'TODOS' OR u.estado = ?) "
            + "ORDER BY p.apellidos, p.nombres";

    public Usuario autenticar(String username, String password) throws SQLException {
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(AUTENTICAR)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !Seguridad.verificar(password, rs.getString("password_hash"))) {
                    return null;
                }
                int id = rs.getInt("id_persona");
                if (Seguridad.esHashAntiguo(rs.getString("password_hash"))) {
                    Sql.actualizar(cn, "UPDATE usuario SET password_hash = ? WHERE id_persona = ?",
                            Seguridad.hashear(password), id);
                }
                return new Usuario(id, rs.getString("username"), rs.getString("nombre"),
                        rs.getInt("id_rol"), rs.getString("rol"), rs.getInt("id_sucursal"),
                        rs.getString("sucursal"), rs.getBoolean("es_matriz"));
            }
        }
    }

    public List<UsuarioFila> listar(String texto, int idRol, String estado) throws SQLException {
        String like = "%" + texto.trim() + "%";
        List<UsuarioFila> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(LISTAR)) {
            Sql.asignar(ps, like, like, like, like, idRol, idRol, estado, estado);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new UsuarioFila(rs.getInt("id_persona"), rs.getString("username"),
                            rs.getString("ci"), rs.getString("nombres"), rs.getString("apellidos"),
                            rs.getString("telefono"), rs.getString("correo"),
                            rs.getInt("id_rol"), rs.getString("rol"), rs.getString("estado"),
                            rs.getInt("id_sucursal")));
                }
            }
        }
        return lista;
    }

    public void crear(UsuarioFila u, String password, int idActor) throws SQLException, NegocioException {
        validarDatos(u);
        String error = Seguridad.validarPolitica(password);
        if (error != null) {
            throw new NegocioException(error);
        }
        Tx.ejecutar(cn -> {
            if (Sql.entero(cn, "SELECT COUNT(*) FROM usuario WHERE username = ?", u.username()) > 0) {
                throw new NegocioException("El nombre de usuario ya existe.");
            }
            if (Sql.entero(cn, "SELECT COUNT(*) FROM persona WHERE ci = ?", u.ci()) > 0) {
                throw new NegocioException("Ya existe una persona registrada con ese CI.");
            }
            int id = Sql.insertar(cn, "INSERT INTO persona (ci, nombres, apellidos, telefono, correo) VALUES (?,?,?,?,?)",
                    u.ci(), u.nombres(), u.apellidos(), vacio(u.telefono()), vacio(u.correo()));
            Sql.actualizar(cn, "INSERT INTO usuario (id_persona, username, password_hash, estado, id_rol, id_sucursal) VALUES (?,?,?, 'ACTIVO', ?, ?)",
                    id, u.username(), Seguridad.hashear(password), u.idRol(), u.idSucursal());
            LogDAO.registrar(cn, idActor, "CREAR_USUARIO", "usuario", "Usuario creado: " + u.username());
            return null;
        });
    }

    public void actualizar(UsuarioFila u, int idActor) throws SQLException, NegocioException {
        validarDatos(u);
        Tx.ejecutar(cn -> {
            if (Sql.entero(cn, "SELECT COUNT(*) FROM usuario WHERE username = ? AND id_persona <> ?",
                    u.username(), u.idPersona()) > 0) {
                throw new NegocioException("El nombre de usuario ya existe.");
            }
            if (Sql.entero(cn, "SELECT COUNT(*) FROM persona WHERE ci = ? AND id_persona <> ?",
                    u.ci(), u.idPersona()) > 0) {
                throw new NegocioException("Ya existe una persona registrada con ese CI.");
            }
            Sql.actualizar(cn, "UPDATE persona SET ci = ?, nombres = ?, apellidos = ?, telefono = ?, correo = ? WHERE id_persona = ?",
                    u.ci(), u.nombres(), u.apellidos(), vacio(u.telefono()), vacio(u.correo()), u.idPersona());
            Sql.actualizar(cn, "UPDATE usuario SET username = ?, id_rol = ?, id_sucursal = ? WHERE id_persona = ?",
                    u.username(), u.idRol(), u.idSucursal(), u.idPersona());
            LogDAO.registrar(cn, idActor, "EDITAR_USUARIO", "usuario", "Usuario editado: " + u.username());
            return null;
        });
    }

    public void cambiarEstado(UsuarioFila u, int idActor) throws SQLException, NegocioException {
        if (u.idPersona() == idActor) {
            throw new NegocioException("No puede desactivar su propio usuario.");
        }
        String nuevo = "ACTIVO".equals(u.estado()) ? "INACTIVO" : "ACTIVO";
        Tx.ejecutar(cn -> {
            if ("INACTIVO".equals(nuevo) && u.idRol() == 1
                    && Sql.entero(cn, "SELECT COUNT(*) FROM usuario WHERE id_rol = 1 AND estado = 'ACTIVO'") <= 1) {
                throw new NegocioException("Debe existir al menos un administrador activo.");
            }
            Sql.actualizar(cn, "UPDATE usuario SET estado = ? WHERE id_persona = ?", nuevo, u.idPersona());
            LogDAO.registrar(cn, idActor, "ACTIVO".equals(nuevo) ? "REACTIVAR_USUARIO" : "DESACTIVAR_USUARIO",
                    "usuario", "Usuario " + u.username() + " -> " + nuevo);
            return null;
        });
    }

    public void restablecerPassword(UsuarioFila u, String password, int idActor) throws SQLException, NegocioException {
        String error = Seguridad.validarPolitica(password);
        if (error != null) {
            throw new NegocioException(error);
        }
        Tx.ejecutar(cn -> {
            Sql.actualizar(cn, "UPDATE usuario SET password_hash = ? WHERE id_persona = ?",
                    Seguridad.hashear(password), u.idPersona());
            LogDAO.registrar(cn, idActor, "RESTABLECER_PASSWORD", "usuario", "Contraseña restablecida: " + u.username());
            return null;
        });
    }

    public void cambiarPropiaPassword(int idUsuario, String actual, String nueva) throws SQLException, NegocioException {
        String error = Seguridad.validarPolitica(nueva);
        if (error != null) {
            throw new NegocioException(error);
        }
        Tx.ejecutar(cn -> {
            String hash = Sql.texto(cn, "SELECT password_hash FROM usuario WHERE id_persona = ?", idUsuario);
            if (!Seguridad.verificar(actual, hash)) {
                throw new NegocioException("La contraseña actual no es correcta.");
            }
            Sql.actualizar(cn, "UPDATE usuario SET password_hash = ? WHERE id_persona = ?",
                    Seguridad.hashear(nueva), idUsuario);
            LogDAO.registrar(cn, idUsuario, "CAMBIAR_PASSWORD", "usuario", "Cambio de contraseña propio");
            return null;
        });
    }

    private void validarDatos(UsuarioFila u) throws NegocioException {
        if (u.username().isBlank() || u.ci().isBlank() || u.nombres().isBlank() || u.apellidos().isBlank()) {
            throw new NegocioException("Usuario, CI, nombres y apellidos son obligatorios.");
        }
        if (!u.username().matches("[A-Za-z0-9._]{4,40}")) {
            throw new NegocioException("El usuario debe tener entre 4 y 40 caracteres (letras, números, punto o guion bajo).");
        }
    }

    private String vacio(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
