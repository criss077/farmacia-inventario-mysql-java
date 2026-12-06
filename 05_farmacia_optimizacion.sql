USE farmacia_db;

DROP TABLE IF EXISTS bench_venta_part;
DROP TABLE IF EXISTS bench_venta;

CREATE TABLE bench_venta (
    id_bench    INT AUTO_INCREMENT PRIMARY KEY,
    fecha_hora  DATETIME      NOT NULL,
    id_usuario  INT           NOT NULL,
    metodo_pago VARCHAR(15)   NOT NULL,
    total       DECIMAL(10,2) NOT NULL
);

INSERT INTO bench_venta (fecha_hora, id_usuario, metodo_pago, total)
SELECT DATE_SUB(v.fecha_hora, INTERVAL k.n DAY), v.id_usuario, v.metodo_pago, v.total + (k.n MOD 7)
FROM venta v
CROSS JOIN (
    SELECT a.d + b.d * 10 + c.d * 100 AS n
    FROM (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) a
    CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) b
    CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7) c
) k;

SELECT COUNT(*) AS filas_benchmark FROM bench_venta;
SELECT MIN(fecha_hora) AS desde, MAX(fecha_hora) AS hasta FROM bench_venta;

CREATE TABLE bench_venta_part (
    id_bench    INT NOT NULL,
    fecha_hora  DATETIME      NOT NULL,
    id_usuario  INT           NOT NULL,
    metodo_pago VARCHAR(15)   NOT NULL,
    total       DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (id_bench, fecha_hora)
)
PARTITION BY RANGE (YEAR(fecha_hora)) (
    PARTITION p2024 VALUES LESS THAN (2025),
    PARTITION p2025 VALUES LESS THAN (2026),
    PARTITION p2026 VALUES LESS THAN (2027),
    PARTITION pfuturo VALUES LESS THAN MAXVALUE
);

INSERT INTO bench_venta_part SELECT id_bench, fecha_hora, id_usuario, metodo_pago, total FROM bench_venta;

ANALYZE TABLE bench_venta_part;

SELECT partition_name, table_rows
FROM information_schema.partitions
WHERE table_schema = 'farmacia_db' AND table_name = 'bench_venta_part'
ORDER BY partition_ordinal_position;

EXPLAIN
SELECT metodo_pago, COUNT(*) AS ventas, SUM(total) AS monto
FROM bench_venta
WHERE fecha_hora BETWEEN '2025-01-01 00:00:00' AND '2025-12-31 23:59:59'
GROUP BY metodo_pago;

EXPLAIN
SELECT metodo_pago, COUNT(*) AS ventas, SUM(total) AS monto
FROM bench_venta_part
WHERE fecha_hora BETWEEN '2025-01-01 00:00:00' AND '2025-12-31 23:59:59'
GROUP BY metodo_pago;

EXPLAIN ANALYZE
SELECT metodo_pago, COUNT(*) AS ventas, SUM(total) AS monto
FROM bench_venta
WHERE fecha_hora BETWEEN '2025-01-01 00:00:00' AND '2025-12-31 23:59:59'
GROUP BY metodo_pago;

EXPLAIN ANALYZE
SELECT metodo_pago, COUNT(*) AS ventas, SUM(total) AS monto
FROM bench_venta_part
WHERE fecha_hora BETWEEN '2025-01-01 00:00:00' AND '2025-12-31 23:59:59'
GROUP BY metodo_pago;

DROP TABLE IF EXISTS bench_venta_part;
DROP TABLE IF EXISTS bench_venta;
