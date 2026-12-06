package com.farmacia.dao;

import com.farmacia.modelo.ConsultaDef;
import com.farmacia.modelo.ResultadoConsulta;
import com.farmacia.util.ConexionBD;
import com.farmacia.util.Sql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ConsultaDAO {

    public ResultadoConsulta ejecutar(String sql, Object... params) throws SQLException {
        long inicio = System.nanoTime();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            Sql.asignar(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                List<String> columnas = new ArrayList<>();
                for (int i = 1; i <= n; i++) {
                    columnas.add(md.getColumnLabel(i));
                }
                List<Object[]> filas = new ArrayList<>();
                while (rs.next()) {
                    Object[] fila = new Object[n];
                    for (int i = 0; i < n; i++) {
                        fila[i] = formatear(rs.getObject(i + 1));
                    }
                    filas.add(fila);
                }
                return new ResultadoConsulta(columnas, filas, (System.nanoTime() - inicio) / 1_000_000);
            }
        }
    }

    private static Object formatear(Object v) {
        if (v instanceof java.sql.Timestamp t) {
            return t.toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }
        if (v instanceof java.sql.Date d) {
            return d.toLocalDate().toString();
        }
        return v;
    }

    public ResultadoConsulta explicar(String sql, Object... params) throws SQLException {
        return ejecutar("EXPLAIN " + sql, params);
    }

    public static List<ConsultaDef> catalogo() {
        return Consultas.TODAS;
    }
}
