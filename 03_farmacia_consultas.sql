USE farmacia_db;

-- OP01
SELECT * FROM medicamento ORDER BY nombre_comercial;

-- OP02
SELECT * FROM medicamento WHERE id_medicamento = 6;

-- OP03
SELECT m.codigo, m.nombre_comercial, m.presentacion, m.precio_venta
FROM medicamento m
WHERE m.estado = 'ACTIVO'
  AND m.id_categoria = 2
  AND m.requiere_receta = TRUE
  AND m.precio_venta BETWEEN 35 AND 50
  AND m.nombre_comercial LIKE '%500 mg'
ORDER BY m.precio_venta;

-- OP04
SELECT id_medicamento, codigo, nombre_comercial, precio_venta
FROM medicamento
WHERE estado = 'ACTIVO'
ORDER BY nombre_comercial;

-- OP05A
SELECT m.codigo, m.nombre_comercial, c.nombre AS categoria
FROM medicamento m
INNER JOIN categoria c ON c.id_categoria = m.id_categoria
WHERE m.estado = 'INACTIVO';

-- OP05B
SELECT id_proveedor, razon_social, correo
FROM proveedor
WHERE estado = 'INACTIVO';

-- OP06
SELECT m.nombre_comercial, l.nro_lote, l.fecha_vencimiento, l.stock_actual
FROM lote l
INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento
WHERE l.stock_actual > 0
ORDER BY l.fecha_vencimiento;

-- OP07
SELECT c.nombre AS categoria,
       COUNT(*) AS medicamentos,
       ROUND(AVG(m.precio_venta), 2) AS precio_promedio
FROM medicamento m
INNER JOIN categoria c ON c.id_categoria = m.id_categoria
WHERE m.estado = 'ACTIVO'
GROUP BY c.nombre
HAVING COUNT(*) >= 2
ORDER BY medicamentos DESC;

-- OP08
SELECT m.nombre_comercial, l.nro_lote, l.fecha_vencimiento,
       DATEDIFF(l.fecha_vencimiento, CURDATE()) AS dias_restantes,
       l.stock_actual
FROM lote l
INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento
WHERE l.stock_actual > 0
  AND l.fecha_vencimiento BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 60 DAY)
ORDER BY dias_restantes;

-- OP09A
SELECT codigo, nombre_comercial, precio_venta
FROM medicamento
WHERE estado = 'ACTIVO'
  AND precio_venta > (SELECT AVG(precio_venta) FROM medicamento WHERE estado = 'ACTIVO')
ORDER BY precio_venta DESC;

-- OP09B
SELECT m.codigo, m.nombre_comercial
FROM medicamento m
WHERE m.id_medicamento IN (SELECT l.id_medicamento
                           FROM lote l
                           WHERE l.fecha_vencimiento < CURDATE() AND l.stock_actual > 0)
ORDER BY m.nombre_comercial;

-- OP10
SELECT v.id_venta, v.fecha_hora, v.metodo_pago, v.total
FROM venta v
WHERE v.estado = 'COMPLETADA'
  AND v.fecha_hora >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)
  AND v.metodo_pago IN ('QR', 'TARJETA')
  AND v.total >= 50
ORDER BY v.total DESC
LIMIT 20;

-- RP01
SELECT
    (SELECT COUNT(*) FROM medicamento WHERE estado = 'ACTIVO') AS medicamentos_activos,
    (SELECT COUNT(*) FROM cliente WHERE estado = 'ACTIVO') AS clientes_activos,
    (SELECT COUNT(*) FROM venta WHERE estado = 'COMPLETADA') AS ventas_completadas,
    (SELECT SUM(total) FROM venta WHERE estado = 'COMPLETADA') AS monto_ventas;

-- RP02
SELECT v.id_venta, v.fecha_hora,
       COALESCE(CONCAT(p.nombres, ' ', p.apellidos), 'Cliente anónimo') AS cliente,
       v.metodo_pago, v.total
FROM venta v
LEFT JOIN persona p ON p.id_persona = v.id_cliente
WHERE v.estado = 'COMPLETADA'
  AND v.fecha_hora BETWEEN '2026-10-01 00:00:00' AND '2026-10-31 23:59:59'
ORDER BY v.fecha_hora;

-- RP03A
SELECT v.metodo_pago,
       COUNT(*) AS ventas,
       SUM(v.total) AS monto_total,
       ROUND(AVG(v.total), 2) AS ticket_promedio
FROM venta v
WHERE v.estado = 'COMPLETADA'
GROUP BY v.metodo_pago
HAVING COUNT(*) > 10
ORDER BY monto_total DESC;

-- RP03B
SELECT CONCAT(p.nombres, ' ', p.apellidos) AS vendedor,
       COUNT(*) AS ventas,
       SUM(v.total) AS monto_total
FROM venta v
INNER JOIN persona p ON p.id_persona = v.id_usuario
WHERE v.estado = 'COMPLETADA'
GROUP BY p.id_persona, p.nombres, p.apellidos
ORDER BY monto_total DESC;

-- RP04
SELECT l.nro_lote, l.fecha_vencimiento, l.stock_actual,
       COALESCE(SUM(dv.cantidad), 0) AS unidades_vendidas
FROM lote l
LEFT JOIN detalle_venta dv ON dv.id_lote = l.id_lote
WHERE l.id_medicamento = 6
GROUP BY l.id_lote, l.nro_lote, l.fecha_vencimiento, l.stock_actual
ORDER BY l.fecha_vencimiento;

-- RP05A
SELECT co.id_compra, co.fecha, pr.razon_social AS proveedor, co.estado, co.total
FROM compra co
INNER JOIN proveedor pr ON pr.id_proveedor = co.id_proveedor
ORDER BY co.fecha DESC;

-- RP05B
SELECT lg.fecha_hora,
       CONCAT(p.nombres, ' ', p.apellidos) AS usuario,
       lg.accion, lg.tabla_afectada, lg.detalle
FROM log_auditoria lg
LEFT JOIN persona p ON p.id_persona = lg.id_usuario
ORDER BY lg.fecha_hora DESC;

-- RP06 / GR4
SELECT m.codigo, m.nombre_comercial,
       SUM(dv.cantidad) AS unidades_vendidas
FROM detalle_venta dv
INNER JOIN venta v ON v.id_venta = dv.id_venta
INNER JOIN lote l ON l.id_lote = dv.id_lote
INNER JOIN medicamento m ON m.id_medicamento = l.id_medicamento
WHERE v.estado = 'COMPLETADA'
GROUP BY m.id_medicamento, m.codigo, m.nombre_comercial
ORDER BY unidades_vendidas DESC
LIMIT 10;

-- RP07A
SELECT * FROM v_alerta_vencimiento ORDER BY dias_restantes, nombre_comercial;

-- RP07B
SELECT * FROM v_alerta_stock_bajo ORDER BY stock_total, nombre_comercial;

-- GR1
SELECT c.nombre AS categoria, COUNT(*) AS cantidad
FROM medicamento m
INNER JOIN categoria c ON c.id_categoria = m.id_categoria
WHERE m.estado = 'ACTIVO'
GROUP BY c.nombre
ORDER BY cantidad DESC;

-- GR2
SELECT pr.razon_social AS proveedor, COUNT(*) AS compras, SUM(co.total) AS monto_total
FROM compra co
INNER JOIN proveedor pr ON pr.id_proveedor = co.id_proveedor
WHERE co.estado = 'REGISTRADA'
GROUP BY pr.razon_social
ORDER BY monto_total DESC;

-- GR3
SELECT CASE WHEN stock_total = 0 THEN 'Sin stock'
            WHEN stock_total <= 20 THEN '1 a 20'
            WHEN stock_total <= 50 THEN '21 a 50'
            WHEN stock_total <= 100 THEN '51 a 100'
            ELSE 'Más de 100' END AS rango,
       COUNT(*) AS medicamentos
FROM v_stock_medicamento
WHERE estado = 'ACTIVO'
GROUP BY rango
ORDER BY MIN(stock_total);

-- GR5
SELECT DATE_FORMAT(v.fecha_hora, '%Y-%m') AS mes,
       COUNT(*) AS ventas,
       SUM(v.total) AS monto_total
FROM venta v
WHERE v.estado = 'COMPLETADA'
GROUP BY DATE_FORMAT(v.fecha_hora, '%Y-%m')
ORDER BY mes;

-- CT01 Plan de cuentas con su nivel
SELECT c.codigo, c.nombre, c.tipo, n.nombre AS nivel
FROM cuenta c
INNER JOIN nivel_cuenta n ON n.id_nivel = c.id_nivel
WHERE c.id_sucursal IS NULL
ORDER BY c.codigo
LIMIT 15;

-- CT02 Libro Diario de un mes en la Casa Matriz
SELECT a.id_asiento, a.fecha, a.tipo, c.codigo, d.debe, d.haber
FROM asiento a
INNER JOIN asiento_detalle d ON d.id_asiento = a.id_asiento
INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta
INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion
WHERE g.id_sucursal = 1 AND a.estado = 'REGISTRADO'
  AND a.fecha BETWEEN '2026-11-01' AND '2026-11-05'
ORDER BY a.fecha, a.id_asiento
LIMIT 12;

-- CT03 Balance de comprobación 2026 de la Casa Matriz
SELECT c.codigo, c.nombre, SUM(d.debe) AS debe, SUM(d.haber) AS haber
FROM asiento_detalle d
INNER JOIN asiento a ON a.id_asiento = d.id_asiento
INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion
INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta
WHERE g.anio = 2026 AND g.id_sucursal = 1 AND a.estado = 'REGISTRADO' AND a.tipo <> 'CIERRE'
GROUP BY c.codigo, c.nombre
ORDER BY c.codigo;

-- CT04 Ejecución presupuestaria 2026 de la Casa Matriz
SELECT cc.nombre AS centro, og.nombre AS objeto, p.monto_asignado,
       (SELECT COALESCE(SUM(m.monto), 0) FROM presupuesto_modificacion m WHERE m.id_presupuesto = p.id_presupuesto) AS modificaciones
FROM presupuesto p
INNER JOIN centro_costo cc ON cc.id_centro = p.id_centro
INNER JOIN objeto_gasto og ON og.id_objeto = p.id_objeto
WHERE p.id_gestion = 4;

-- CT05 Verificación de partida doble: asientos que no cuadran (debe devolver 0 filas)
SELECT * FROM v_asiento_cuadre WHERE diferencia <> 0;

-- CT06 Ingresos por sucursal en 2026
SELECT s.nombre AS sucursal, SUM(d.haber) AS ingresos
FROM asiento_detalle d
INNER JOIN asiento a ON a.id_asiento = d.id_asiento
INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion
INNER JOIN sucursal s ON s.id_sucursal = g.id_sucursal
INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta
WHERE g.anio = 2026 AND c.tipo = 'INGRESOS' AND a.estado = 'REGISTRADO' AND a.tipo <> 'CIERRE'
GROUP BY s.nombre;
