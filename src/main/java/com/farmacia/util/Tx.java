package com.farmacia.util;

import java.sql.Connection;
import java.sql.SQLException;

public final class Tx {

    @FunctionalInterface
    public interface Trabajo<T> {
        T ejecutar(Connection cn) throws SQLException, NegocioException;
    }

    private Tx() {
    }

    public static <T> T ejecutar(Trabajo<T> trabajo) throws SQLException, NegocioException {
        try (Connection cn = ConexionBD.obtener()) {
            cn.setAutoCommit(false);
            try {
                T resultado = trabajo.ejecutar(cn);
                cn.commit();
                return resultado;
            } catch (SQLException | NegocioException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }
}
