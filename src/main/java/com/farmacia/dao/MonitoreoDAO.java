package com.farmacia.dao;

import com.farmacia.modelo.ResultadoConsulta;
import com.farmacia.util.ConexionBD;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MonitoreoDAO {

    public static final String[] VARIABLES = {"Uptime", "Threads_connected", "Threads_running", "Connections",
        "Aborted_connects", "Max_used_connections", "Questions", "Slow_queries", "Com_select", "Com_insert",
        "Com_update", "Com_delete", "Bytes_received", "Bytes_sent", "Innodb_buffer_pool_read_requests",
        "Innodb_buffer_pool_reads", "Handler_read_key", "Handler_read_rnd_next", "Created_tmp_tables"};

    public Map<String, String> estado() throws SQLException {
        Map<String, String> mapa = new LinkedHashMap<>();
        try (Connection cn = ConexionBD.obtener();
             Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SHOW GLOBAL STATUS")) {
            Map<String, String> todo = new LinkedHashMap<>();
            while (rs.next()) {
                todo.put(rs.getString(1), rs.getString(2));
            }
            for (String v : VARIABLES) {
                if (todo.containsKey(v)) {
                    mapa.put(v, todo.get(v));
                }
            }
        }
        return mapa;
    }

    public ResultadoConsulta tamanoTablas() throws SQLException {
        return new ConsultaDAO().ejecutar(
                "SELECT table_name AS tabla, table_rows AS filas_aprox, "
                + "ROUND(data_length / 1024, 1) AS datos_kb, ROUND(index_length / 1024, 1) AS indices_kb "
                + "FROM information_schema.tables WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE' "
                + "ORDER BY data_length DESC");
    }

    public ResultadoConsulta consultasLentas() throws SQLException {
        return new ConsultaDAO().ejecutar(
                "SELECT LEFT(digest_text, 120) AS consulta, count_star AS ejecuciones, "
                + "ROUND(avg_timer_wait / 1000000000, 2) AS promedio_ms, ROUND(sum_timer_wait / 1000000000000, 3) AS total_s "
                + "FROM performance_schema.events_statements_summary_by_digest "
                + "WHERE schema_name = DATABASE() ORDER BY sum_timer_wait DESC LIMIT 10");
    }

    public List<String[]> filasEstado() throws SQLException {
        List<String[]> filas = new ArrayList<>();
        estado().forEach((k, v) -> filas.add(new String[]{k, v}));
        return filas;
    }
}
