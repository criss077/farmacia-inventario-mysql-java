package com.farmacia.dao;

import com.farmacia.modelo.ConsultaDef;
import com.farmacia.modelo.ConsultaDef.Param;
import com.farmacia.modelo.ConsultaDef.Tipo;

import java.util.List;

final class Consultas {

    private Consultas() {
    }

    static final List<ConsultaDef> TODAS = List.of(
        new ConsultaDef("OP01", "Listado general de medicamentos", "Todos los medicamentos ordenados por nombre comercial.",
                """
                SELECT * FROM medicamento ORDER BY nombre_comercial
                """,
                List.of()),
        new ConsultaDef("OP02", "Búsqueda de medicamento por identificador", "Consulta puntual por clave primaria.",
                """
                SELECT * FROM medicamento WHERE id_medicamento = ?
                """,
                List.of(new Param("ID del medicamento", Tipo.ENTERO, "6"))),
        new ConsultaDef("OP03", "Búsqueda avanzada con filtros combinados", "Medicamentos activos de una categoría con receta, rango de precio y patrón de nombre.",
                """
                SELECT m.codigo, m.nombre_comercial, m.presentacion, m.precio_venta
                FROM medicamento m
                WHERE m.estado = 'ACTIVO'
                  AND m.id_categoria = ?
                  AND m.requiere_receta = TRUE
                  AND m.precio_venta BETWEEN ? AND ?
                  AND m.nombre_comercial LIKE ?
                ORDER BY m.precio_venta
                """,
                List.of(new Param("ID de categoría", Tipo.ENTERO, "2"), new Param("Precio mínimo", Tipo.DECIMAL, "35"), new Param("Precio máximo", Tipo.DECIMAL, "50"), new Param("Patrón del nombre (LIKE)", Tipo.TEXTO, "%500 mg"))),
        new ConsultaDef("OP04", "Medicamentos activos para selección", "Datos básicos de los medicamentos activos (lista de selección de ventas y compras).",
                """
                SELECT id_medicamento, codigo, nombre_comercial, precio_venta
                FROM medicamento
                WHERE estado = 'ACTIVO'
                ORDER BY nombre_comercial
                """,
                List.of()),
        new ConsultaDef("OP05A", "Medicamentos inactivos", "Medicamentos dados de baja lógica con su categoría.",
                """
                SELECT m.codigo, m.nombre_comercial, c.nombre AS categoria
                FROM medicamento m
                INNER JOIN categoria c ON c.id_categoria = m.id_categoria
                WHERE m.estado = 'INACTIVO'
                """,
                List.of()),
        new ConsultaDef("OP05B", "Proveedores inactivos", "Proveedores dados de baja lógica.",
                """
                SELECT id_proveedor, razon_social, correo
                FROM proveedor
                WHERE estado = 'INACTIVO'
                """,
                List.of()),
        new ConsultaDef("OP06", "Lotes con stock", "Lotes con existencias, ordenados por fecha de vencimiento.",
                """
                SELECT m.nombre_comercial, l.nro_lote, l.fecha_vencimiento, l.stock_actual
                FROM lote l
                INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento
                WHERE l.stock_actual > 0
                ORDER BY l.fecha_vencimiento
                """,
                List.of()),
        new ConsultaDef("OP07", "Resumen por categoría", "Agregados por categoría con filtro HAVING (mínimo 2 medicamentos).",
                """
                SELECT c.nombre AS categoria,
                       COUNT(*) AS medicamentos,
                       ROUND(AVG(m.precio_venta), 2) AS precio_promedio
                FROM medicamento m
                INNER JOIN categoria c ON c.id_categoria = m.id_categoria
                WHERE m.estado = 'ACTIVO'
                GROUP BY c.nombre
                HAVING COUNT(*) >= 2
                ORDER BY medicamentos DESC
                """,
                List.of()),
        new ConsultaDef("OP08", "Lotes próximos a vencer", "Lotes con stock que vencen dentro del plazo indicado.",
                """
                SELECT m.nombre_comercial, l.nro_lote, l.fecha_vencimiento,
                       DATEDIFF(l.fecha_vencimiento, CURDATE()) AS dias_restantes,
                       l.stock_actual
                FROM lote l
                INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento
                WHERE l.stock_actual > 0
                  AND l.fecha_vencimiento BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL ? DAY)
                ORDER BY dias_restantes
                """,
                List.of(new Param("Días de anticipación", Tipo.ENTERO, "60"))),
        new ConsultaDef("OP09A", "Medicamentos sobre el precio promedio", "Subconsulta escalar sobre el precio de venta.",
                """
                SELECT codigo, nombre_comercial, precio_venta
                FROM medicamento
                WHERE estado = 'ACTIVO'
                  AND precio_venta > (SELECT AVG(precio_venta) FROM medicamento WHERE estado = 'ACTIVO')
                ORDER BY precio_venta DESC
                """,
                List.of()),
        new ConsultaDef("OP09B", "Medicamentos con lotes vencidos y stock", "Subconsulta con IN sobre lotes vencidos.",
                """
                SELECT m.codigo, m.nombre_comercial
                FROM medicamento m
                WHERE m.id_medicamento IN (SELECT l.id_medicamento
                                           FROM lote l
                                           WHERE l.fecha_vencimiento < CURDATE() AND l.stock_actual > 0)
                ORDER BY m.nombre_comercial
                """,
                List.of()),
        new ConsultaDef("OP10", "Ventas recientes por QR o tarjeta", "Ventas completadas del período con monto mínimo.",
                """
                SELECT v.id_venta, v.fecha_hora, v.metodo_pago, v.total
                FROM venta v
                WHERE v.estado = 'COMPLETADA'
                  AND v.fecha_hora >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                  AND v.metodo_pago IN ('QR', 'TARJETA')
                  AND v.total >= ?
                ORDER BY v.total DESC
                LIMIT 20
                """,
                List.of(new Param("Últimos N días", Tipo.ENTERO, "30"), new Param("Total mínimo (Bs)", Tipo.DECIMAL, "50"))),
        new ConsultaDef("RP01", "Resumen general del sistema", "Indicadores globales del inventario y las operaciones.",
                """
                SELECT
                    (SELECT COUNT(*) FROM medicamento WHERE estado = 'ACTIVO') AS medicamentos_activos,
                    (SELECT COUNT(*) FROM cliente WHERE estado = 'ACTIVO') AS clientes_activos,
                    (SELECT COUNT(*) FROM venta WHERE estado = 'COMPLETADA') AS ventas_completadas,
                    (SELECT SUM(total) FROM venta WHERE estado = 'COMPLETADA') AS monto_ventas
                """,
                List.of()),
        new ConsultaDef("RP02", "Ventas por rango de fechas", "Detalle de ventas completadas entre dos fechas (dd/MM/aaaa).",
                """
                SELECT v.id_venta, v.fecha_hora,
                       COALESCE(CONCAT(p.nombres, ' ', p.apellidos), 'Cliente anónimo') AS cliente,
                       v.metodo_pago, v.total
                FROM venta v
                LEFT JOIN persona p ON p.id_persona = v.id_cliente
                WHERE v.estado = 'COMPLETADA'
                  AND v.fecha_hora BETWEEN ? AND ?
                ORDER BY v.fecha_hora
                """,
                List.of(new Param("Desde", Tipo.FECHA, "01/10/2026"), new Param("Hasta", Tipo.FECHA, "31/10/2026"))),
        new ConsultaDef("RP03A", "Ventas por método de pago", "Resumen por método de pago con HAVING (mínimo de ventas).",
                """
                SELECT v.metodo_pago,
                       COUNT(*) AS ventas,
                       SUM(v.total) AS monto_total,
                       ROUND(AVG(v.total), 2) AS ticket_promedio
                FROM venta v
                WHERE v.estado = 'COMPLETADA'
                GROUP BY v.metodo_pago
                HAVING COUNT(*) > ?
                ORDER BY monto_total DESC
                """,
                List.of(new Param("Mínimo de ventas", Tipo.ENTERO, "10"))),
        new ConsultaDef("RP03B", "Ventas por vendedor", "Monto y cantidad de ventas por usuario vendedor.",
                """
                SELECT CONCAT(p.nombres, ' ', p.apellidos) AS vendedor,
                       COUNT(*) AS ventas,
                       SUM(v.total) AS monto_total
                FROM venta v
                INNER JOIN persona p ON p.id_persona = v.id_usuario
                WHERE v.estado = 'COMPLETADA'
                GROUP BY p.id_persona, p.nombres, p.apellidos
                ORDER BY monto_total DESC
                """,
                List.of()),
        new ConsultaDef("RP04", "Historial de un medicamento por lote", "Lotes de un medicamento con unidades vendidas.",
                """
                SELECT l.nro_lote, l.fecha_vencimiento, l.stock_actual,
                       COALESCE(SUM(dv.cantidad), 0) AS unidades_vendidas
                FROM lote l
                LEFT JOIN detalle_venta dv ON dv.id_lote = l.id_lote
                WHERE l.id_medicamento = ?
                GROUP BY l.id_lote, l.nro_lote, l.fecha_vencimiento, l.stock_actual
                ORDER BY l.fecha_vencimiento
                """,
                List.of(new Param("ID del medicamento", Tipo.ENTERO, "6"))),
        new ConsultaDef("RP05A", "Historial de compras", "Compras registradas con su proveedor.",
                """
                SELECT co.id_compra, co.fecha, pr.razon_social AS proveedor, co.estado, co.total
                FROM compra co
                INNER JOIN proveedor pr ON pr.id_proveedor = co.id_proveedor
                ORDER BY co.fecha DESC
                """,
                List.of()),
        new ConsultaDef("RP05B", "Bitácora de auditoría", "Registro de acciones del sistema.",
                """
                SELECT lg.fecha_hora,
                       CONCAT(p.nombres, ' ', p.apellidos) AS usuario,
                       lg.accion, lg.tabla_afectada, lg.detalle
                FROM log_auditoria lg
                LEFT JOIN persona p ON p.id_persona = lg.id_usuario
                ORDER BY lg.fecha_hora DESC
                """,
                List.of()),
        new ConsultaDef("RP06", "Top 10 medicamentos más vendidos", "Ranking por unidades vendidas.",
                """
                SELECT m.codigo, m.nombre_comercial,
                       SUM(dv.cantidad) AS unidades_vendidas
                FROM detalle_venta dv
                INNER JOIN venta v ON v.id_venta = dv.id_venta
                INNER JOIN lote l ON l.id_lote = dv.id_lote
                INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento
                WHERE v.estado = 'COMPLETADA'
                GROUP BY m.id_medicamento, m.codigo, m.nombre_comercial
                ORDER BY unidades_vendidas DESC
                LIMIT 10
                """,
                List.of()),
        new ConsultaDef("RP07A", "Alerta de vencimiento", "Vista de lotes por vencer o vencidos.",
                """
                SELECT * FROM v_alerta_vencimiento ORDER BY dias_restantes, nombre_comercial
                """,
                List.of()),
        new ConsultaDef("RP07B", "Alerta de stock bajo", "Vista de medicamentos bajo su stock mínimo.",
                """
                SELECT * FROM v_alerta_stock_bajo ORDER BY stock_total, nombre_comercial
                """,
                List.of())
    );
}
