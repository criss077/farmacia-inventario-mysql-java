USE farmacia_db;

CREATE ROLE IF NOT EXISTS rol_admin, rol_farmaceutico, rol_almacenero, rol_auditor, rol_contador, rol_auxiliar, rol_respaldo;

GRANT SELECT, INSERT, UPDATE, DELETE, SHOW VIEW ON farmacia_db.* TO rol_admin;

GRANT SELECT ON farmacia_db.medicamento TO rol_farmaceutico;
GRANT SELECT ON farmacia_db.categoria TO rol_farmaceutico;
GRANT SELECT ON farmacia_db.laboratorio TO rol_farmaceutico;
GRANT SELECT, UPDATE ON farmacia_db.lote TO rol_farmaceutico;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.persona TO rol_farmaceutico;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.cliente TO rol_farmaceutico;
GRANT SELECT, INSERT ON farmacia_db.venta TO rol_farmaceutico;
GRANT SELECT, INSERT ON farmacia_db.detalle_venta TO rol_farmaceutico;
GRANT INSERT ON farmacia_db.log_auditoria TO rol_farmaceutico;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_stock_medicamento TO rol_farmaceutico;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_alerta_vencimiento TO rol_farmaceutico;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_alerta_stock_bajo TO rol_farmaceutico;

GRANT SELECT, INSERT, UPDATE ON farmacia_db.medicamento TO rol_almacenero;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.lote TO rol_almacenero;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.proveedor TO rol_almacenero;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.proveedor_telefono TO rol_almacenero;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.compra TO rol_almacenero;
GRANT SELECT, INSERT ON farmacia_db.detalle_compra TO rol_almacenero;
GRANT SELECT ON farmacia_db.categoria TO rol_almacenero;
GRANT SELECT ON farmacia_db.laboratorio TO rol_almacenero;
GRANT INSERT ON farmacia_db.log_auditoria TO rol_almacenero;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_stock_medicamento TO rol_almacenero;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_alerta_vencimiento TO rol_almacenero;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_alerta_stock_bajo TO rol_almacenero;

GRANT SELECT ON farmacia_db.medicamento TO rol_auditor;
GRANT SELECT ON farmacia_db.categoria TO rol_auditor;
GRANT SELECT ON farmacia_db.laboratorio TO rol_auditor;
GRANT SELECT ON farmacia_db.lote TO rol_auditor;
GRANT SELECT ON farmacia_db.proveedor TO rol_auditor;
GRANT SELECT ON farmacia_db.compra TO rol_auditor;
GRANT SELECT ON farmacia_db.detalle_compra TO rol_auditor;
GRANT SELECT ON farmacia_db.venta TO rol_auditor;
GRANT SELECT ON farmacia_db.detalle_venta TO rol_auditor;
GRANT SELECT ON farmacia_db.log_auditoria TO rol_auditor;
GRANT SELECT (id_persona, nombres, apellidos) ON farmacia_db.persona TO rol_auditor;
GRANT SELECT (id_persona, username, estado, id_rol) ON farmacia_db.usuario TO rol_auditor;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_stock_medicamento TO rol_auditor;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_alerta_vencimiento TO rol_auditor;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_alerta_stock_bajo TO rol_auditor;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_detalle_ventas TO rol_auditor;

GRANT SELECT ON farmacia_db.sucursal TO rol_contador, rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.moneda TO rol_contador, rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.nivel_cuenta TO rol_contador, rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.gestion_contable TO rol_contador, rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.cuenta TO rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.centro_costo TO rol_contador, rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.objeto_gasto TO rol_contador, rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.presupuesto TO rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.presupuesto_modificacion TO rol_contador, rol_auxiliar, rol_auditor;
GRANT SELECT ON farmacia_db.asiento TO rol_auditor;
GRANT SELECT ON farmacia_db.asiento_detalle TO rol_auditor;
GRANT SELECT, SHOW VIEW ON farmacia_db.v_asiento_cuadre TO rol_contador, rol_auxiliar, rol_auditor;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.cuenta TO rol_contador;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.gestion_contable TO rol_contador;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.presupuesto TO rol_contador;
GRANT SELECT, INSERT, UPDATE ON farmacia_db.asiento TO rol_contador, rol_auxiliar;
GRANT SELECT, INSERT ON farmacia_db.asiento_detalle TO rol_contador, rol_auxiliar;
GRANT SELECT ON farmacia_db.persona TO rol_contador, rol_auxiliar;
GRANT SELECT (id_persona, username, estado, id_rol, id_sucursal) ON farmacia_db.usuario TO rol_contador, rol_auxiliar;
GRANT INSERT ON farmacia_db.log_auditoria TO rol_contador, rol_auxiliar;
GRANT SELECT ON farmacia_db.venta TO rol_contador;
GRANT SELECT ON farmacia_db.compra TO rol_contador;

GRANT SELECT, SHOW VIEW, LOCK TABLES ON farmacia_db.* TO rol_respaldo;

CREATE USER IF NOT EXISTS 'app_admin'@'localhost' IDENTIFIED BY 'AdminDB#2026';
CREATE USER IF NOT EXISTS 'app_farmaceutico'@'localhost' IDENTIFIED BY 'FarmaDB#2026';
CREATE USER IF NOT EXISTS 'app_almacenero'@'localhost' IDENTIFIED BY 'AlmaDB#2026';
CREATE USER IF NOT EXISTS 'app_auditor'@'localhost' IDENTIFIED BY 'AudiDB#2026';
CREATE USER IF NOT EXISTS 'app_contador'@'localhost' IDENTIFIED BY 'ContDB#2026';
CREATE USER IF NOT EXISTS 'app_auxiliar'@'localhost' IDENTIFIED BY 'AuxiDB#2026';
CREATE USER IF NOT EXISTS 'app_respaldo'@'localhost' IDENTIFIED BY 'RespDB#2026';

GRANT rol_admin TO 'app_admin'@'localhost';
GRANT rol_farmaceutico TO 'app_farmaceutico'@'localhost';
GRANT rol_almacenero TO 'app_almacenero'@'localhost';
GRANT rol_auditor TO 'app_auditor'@'localhost';
GRANT rol_contador TO 'app_contador'@'localhost';
GRANT rol_auxiliar TO 'app_auxiliar'@'localhost';
GRANT rol_respaldo TO 'app_respaldo'@'localhost';

SET DEFAULT ROLE ALL TO 'app_admin'@'localhost', 'app_farmaceutico'@'localhost',
    'app_almacenero'@'localhost', 'app_auditor'@'localhost', 'app_contador'@'localhost',
    'app_auxiliar'@'localhost', 'app_respaldo'@'localhost';

CREATE USER IF NOT EXISTS 'farmacia_app'@'localhost' IDENTIFIED BY 'Farmacia2026';
GRANT SELECT, INSERT, UPDATE, DELETE, SHOW VIEW ON farmacia_db.* TO 'farmacia_app'@'localhost';

FLUSH PRIVILEGES;

SHOW GRANTS FOR rol_farmaceutico;
SHOW GRANTS FOR rol_almacenero;
SHOW GRANTS FOR rol_auditor;
SHOW GRANTS FOR rol_contador;
SHOW GRANTS FOR rol_auxiliar;
SHOW GRANTS FOR 'app_auditor'@'localhost' USING rol_auditor;
