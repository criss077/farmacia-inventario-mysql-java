CREATE DATABASE IF NOT EXISTS farmacia_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE farmacia_db;

CREATE TABLE rol (
    id_rol      INT AUTO_INCREMENT PRIMARY KEY,
    nombre      VARCHAR(40) NOT NULL,
    descripcion VARCHAR(150),
    CONSTRAINT uq_rol_nombre UNIQUE (nombre)
);

CREATE TABLE persona (
    id_persona     INT AUTO_INCREMENT PRIMARY KEY,
    ci             VARCHAR(20) NOT NULL,
    nombres        VARCHAR(80) NOT NULL,
    apellidos      VARCHAR(80) NOT NULL,
    telefono       VARCHAR(20),
    correo         VARCHAR(100),
    direccion      VARCHAR(150),
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_persona_ci UNIQUE (ci)
);

CREATE TABLE sucursal (
    id_sucursal INT AUTO_INCREMENT PRIMARY KEY,
    nombre      VARCHAR(60) NOT NULL,
    ciudad      VARCHAR(40) NOT NULL,
    direccion   VARCHAR(120),
    id_gerente  INT,
    es_matriz   BOOLEAN NOT NULL DEFAULT FALSE,
    estado      VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_sucursal_nombre UNIQUE (nombre),
    CONSTRAINT ck_sucursal_estado CHECK (estado IN ('ACTIVO','INACTIVO')),
    CONSTRAINT fk_sucursal_gerente FOREIGN KEY (id_gerente) REFERENCES persona(id_persona)
);

CREATE TABLE usuario (
    id_persona    INT PRIMARY KEY,
    username      VARCHAR(40)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    estado        VARCHAR(10)  NOT NULL DEFAULT 'ACTIVO',
    id_rol        INT NOT NULL,
    id_sucursal   INT NOT NULL,
    CONSTRAINT uq_usuario_username UNIQUE (username),
    CONSTRAINT ck_usuario_estado CHECK (estado IN ('ACTIVO','INACTIVO')),
    CONSTRAINT fk_usuario_persona FOREIGN KEY (id_persona) REFERENCES persona(id_persona),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol(id_rol),
    CONSTRAINT fk_usuario_sucursal FOREIGN KEY (id_sucursal) REFERENCES sucursal(id_sucursal)
);

CREATE TABLE cliente (
    id_persona   INT PRIMARY KEY,
    tipo_cliente VARCHAR(15) NOT NULL DEFAULT 'GENERAL',
    estado       VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT ck_cliente_tipo CHECK (tipo_cliente IN ('GENERAL','FRECUENTE','INSTITUCIONAL')),
    CONSTRAINT ck_cliente_estado CHECK (estado IN ('ACTIVO','INACTIVO')),
    CONSTRAINT fk_cliente_persona FOREIGN KEY (id_persona) REFERENCES persona(id_persona)
);

CREATE TABLE categoria (
    id_categoria INT AUTO_INCREMENT PRIMARY KEY,
    nombre       VARCHAR(60) NOT NULL,
    descripcion  VARCHAR(150),
    CONSTRAINT uq_categoria_nombre UNIQUE (nombre)
);

CREATE TABLE laboratorio (
    id_laboratorio INT AUTO_INCREMENT PRIMARY KEY,
    nombre         VARCHAR(80) NOT NULL,
    pais           VARCHAR(50),
    CONSTRAINT uq_laboratorio_nombre UNIQUE (nombre)
);

CREATE TABLE medicamento (
    id_medicamento   INT AUTO_INCREMENT PRIMARY KEY,
    codigo           VARCHAR(20)   NOT NULL,
    nombre_comercial VARCHAR(100)  NOT NULL,
    principio_activo VARCHAR(100)  NOT NULL,
    presentacion     VARCHAR(60)   NOT NULL,
    precio_venta     DECIMAL(10,2) NOT NULL,
    stock_minimo     INT           NOT NULL DEFAULT 10,
    requiere_receta  BOOLEAN       NOT NULL DEFAULT FALSE,
    estado           VARCHAR(10)   NOT NULL DEFAULT 'ACTIVO',
    id_categoria     INT NOT NULL,
    id_laboratorio   INT NOT NULL,
    CONSTRAINT uq_medicamento_codigo UNIQUE (codigo),
    CONSTRAINT ck_medicamento_precio CHECK (precio_venta > 0),
    CONSTRAINT ck_medicamento_stockmin CHECK (stock_minimo >= 0),
    CONSTRAINT ck_medicamento_estado CHECK (estado IN ('ACTIVO','INACTIVO')),
    CONSTRAINT fk_med_categoria FOREIGN KEY (id_categoria) REFERENCES categoria(id_categoria),
    CONSTRAINT fk_med_laboratorio FOREIGN KEY (id_laboratorio) REFERENCES laboratorio(id_laboratorio)
);

CREATE TABLE proveedor (
    id_proveedor INT AUTO_INCREMENT PRIMARY KEY,
    razon_social VARCHAR(100) NOT NULL,
    correo       VARCHAR(100),
    direccion    VARCHAR(150),
    estado       VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_proveedor_razon UNIQUE (razon_social),
    CONSTRAINT ck_proveedor_estado CHECK (estado IN ('ACTIVO','INACTIVO'))
);

CREATE TABLE proveedor_telefono (
    id_proveedor INT         NOT NULL,
    telefono     VARCHAR(20) NOT NULL,
    PRIMARY KEY (id_proveedor, telefono),
    CONSTRAINT fk_provtel_proveedor FOREIGN KEY (id_proveedor)
        REFERENCES proveedor(id_proveedor) ON DELETE CASCADE
);

CREATE TABLE lote (
    id_lote           INT AUTO_INCREMENT PRIMARY KEY,
    id_medicamento    INT         NOT NULL,
    nro_lote          VARCHAR(30) NOT NULL,
    fecha_vencimiento DATE        NOT NULL,
    stock_actual      INT         NOT NULL DEFAULT 0,
    estado            VARCHAR(10) NOT NULL DEFAULT 'VIGENTE',
    CONSTRAINT uq_lote_med_nro UNIQUE (id_medicamento, nro_lote),
    CONSTRAINT ck_lote_stock CHECK (stock_actual >= 0),
    CONSTRAINT ck_lote_estado CHECK (estado IN ('VIGENTE','AGOTADO','VENCIDO','INACTIVO')),
    CONSTRAINT fk_lote_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamento(id_medicamento)
);

CREATE TABLE compra (
    id_compra    INT AUTO_INCREMENT PRIMARY KEY,
    fecha        DATE          NOT NULL,
    total        DECIMAL(12,2) NOT NULL DEFAULT 0,
    estado       VARCHAR(12)   NOT NULL DEFAULT 'REGISTRADA',
    id_proveedor INT NOT NULL,
    id_usuario   INT NOT NULL,
    CONSTRAINT ck_compra_total CHECK (total >= 0),
    CONSTRAINT ck_compra_estado CHECK (estado IN ('REGISTRADA','ANULADA')),
    CONSTRAINT fk_compra_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedor(id_proveedor),
    CONSTRAINT fk_compra_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_persona)
);

CREATE TABLE detalle_compra (
    id_compra       INT NOT NULL,
    id_lote         INT NOT NULL,
    cantidad        INT NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (id_compra, id_lote),
    CONSTRAINT ck_dcompra_cant CHECK (cantidad > 0),
    CONSTRAINT ck_dcompra_precio CHECK (precio_unitario >= 0),
    CONSTRAINT fk_dcompra_compra FOREIGN KEY (id_compra) REFERENCES compra(id_compra),
    CONSTRAINT fk_dcompra_lote FOREIGN KEY (id_lote) REFERENCES lote(id_lote)
);

CREATE TABLE venta (
    id_venta    INT AUTO_INCREMENT PRIMARY KEY,
    fecha_hora  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total       DECIMAL(12,2) NOT NULL DEFAULT 0,
    metodo_pago VARCHAR(15)   NOT NULL DEFAULT 'EFECTIVO',
    estado      VARCHAR(12)   NOT NULL DEFAULT 'COMPLETADA',
    id_usuario  INT NOT NULL,
    id_cliente  INT NULL,
    CONSTRAINT ck_venta_total CHECK (total >= 0),
    CONSTRAINT ck_venta_pago CHECK (metodo_pago IN ('EFECTIVO','TARJETA','QR','TRANSFERENCIA')),
    CONSTRAINT ck_venta_estado CHECK (estado IN ('COMPLETADA','ANULADA')),
    CONSTRAINT fk_venta_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_persona),
    CONSTRAINT fk_venta_cliente FOREIGN KEY (id_cliente) REFERENCES cliente(id_persona)
);

CREATE TABLE detalle_venta (
    id_venta        INT NOT NULL,
    id_lote         INT NOT NULL,
    cantidad        INT NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (id_venta, id_lote),
    CONSTRAINT ck_dventa_cant CHECK (cantidad > 0),
    CONSTRAINT ck_dventa_precio CHECK (precio_unitario >= 0),
    CONSTRAINT fk_dventa_venta FOREIGN KEY (id_venta) REFERENCES venta(id_venta),
    CONSTRAINT fk_dventa_lote FOREIGN KEY (id_lote) REFERENCES lote(id_lote)
);

CREATE TABLE log_auditoria (
    id_log         BIGINT AUTO_INCREMENT PRIMARY KEY,
    fecha_hora     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario     INT NULL,
    accion         VARCHAR(40) NOT NULL,
    tabla_afectada VARCHAR(40) NOT NULL,
    detalle        VARCHAR(500),
    CONSTRAINT fk_log_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_persona) ON DELETE SET NULL
);

CREATE TABLE moneda (
    id_moneda   INT AUTO_INCREMENT PRIMARY KEY,
    codigo      VARCHAR(3)    NOT NULL,
    nombre      VARCHAR(40)   NOT NULL,
    simbolo     VARCHAR(6)    NOT NULL,
    tipo_cambio DECIMAL(12,6) NOT NULL DEFAULT 1,
    es_base     BOOLEAN       NOT NULL DEFAULT FALSE,
    estado      VARCHAR(10)   NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_moneda_codigo UNIQUE (codigo),
    CONSTRAINT ck_moneda_cambio CHECK (tipo_cambio > 0),
    CONSTRAINT ck_moneda_estado CHECK (estado IN ('ACTIVO','INACTIVO'))
);

CREATE TABLE gestion_contable (
    id_gestion   INT AUTO_INCREMENT PRIMARY KEY,
    id_sucursal  INT         NOT NULL,
    anio         INT         NOT NULL,
    fecha_inicio DATE        NOT NULL,
    fecha_fin    DATE        NOT NULL,
    estado       VARCHAR(10) NOT NULL DEFAULT 'ABIERTA',
    CONSTRAINT uq_gestion_sucursal_anio UNIQUE (id_sucursal, anio),
    CONSTRAINT ck_gestion_fechas CHECK (fecha_fin > fecha_inicio),
    CONSTRAINT ck_gestion_estado CHECK (estado IN ('ABIERTA','CERRADA')),
    CONSTRAINT fk_gestion_sucursal FOREIGN KEY (id_sucursal) REFERENCES sucursal(id_sucursal)
);

CREATE TABLE nivel_cuenta (
    id_nivel          INT PRIMARY KEY,
    nombre            VARCHAR(20) NOT NULL,
    acepta_movimiento BOOLEAN     NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_nivel_nombre UNIQUE (nombre)
);

CREATE TABLE cuenta (
    id_cuenta   INT AUTO_INCREMENT PRIMARY KEY,
    codigo      VARCHAR(20) NOT NULL,
    nombre      VARCHAR(80) NOT NULL,
    tipo        VARCHAR(10) NOT NULL,
    id_nivel    INT         NOT NULL,
    id_padre    INT,
    id_sucursal INT,
    estado      VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_cuenta_codigo UNIQUE (codigo),
    CONSTRAINT ck_cuenta_tipo CHECK (tipo IN ('ACTIVO','PASIVO','CAPITAL','INGRESOS','EGRESOS','ORDEN')),
    CONSTRAINT ck_cuenta_estado CHECK (estado IN ('ACTIVO','INACTIVO')),
    CONSTRAINT fk_cuenta_nivel FOREIGN KEY (id_nivel) REFERENCES nivel_cuenta(id_nivel),
    CONSTRAINT fk_cuenta_padre FOREIGN KEY (id_padre) REFERENCES cuenta(id_cuenta),
    CONSTRAINT fk_cuenta_sucursal FOREIGN KEY (id_sucursal) REFERENCES sucursal(id_sucursal)
);

CREATE TABLE centro_costo (
    id_centro   INT AUTO_INCREMENT PRIMARY KEY,
    nombre      VARCHAR(40) NOT NULL,
    descripcion VARCHAR(120),
    CONSTRAINT uq_centro_nombre UNIQUE (nombre)
);

CREATE TABLE objeto_gasto (
    id_objeto INT AUTO_INCREMENT PRIMARY KEY,
    codigo    VARCHAR(10) NOT NULL,
    nombre    VARCHAR(60) NOT NULL,
    id_cuenta INT         NOT NULL,
    CONSTRAINT uq_objeto_codigo UNIQUE (codigo),
    CONSTRAINT fk_objeto_cuenta FOREIGN KEY (id_cuenta) REFERENCES cuenta(id_cuenta)
);

CREATE TABLE presupuesto (
    id_presupuesto INT AUTO_INCREMENT PRIMARY KEY,
    id_gestion     INT           NOT NULL,
    id_centro      INT           NOT NULL,
    id_objeto      INT           NOT NULL,
    monto_asignado DECIMAL(12,2) NOT NULL,
    CONSTRAINT uq_presupuesto UNIQUE (id_gestion, id_centro, id_objeto),
    CONSTRAINT ck_presupuesto_monto CHECK (monto_asignado > 0),
    CONSTRAINT fk_presupuesto_gestion FOREIGN KEY (id_gestion) REFERENCES gestion_contable(id_gestion),
    CONSTRAINT fk_presupuesto_centro FOREIGN KEY (id_centro) REFERENCES centro_costo(id_centro),
    CONSTRAINT fk_presupuesto_objeto FOREIGN KEY (id_objeto) REFERENCES objeto_gasto(id_objeto)
);

CREATE TABLE presupuesto_modificacion (
    id_modificacion     INT AUTO_INCREMENT PRIMARY KEY,
    id_presupuesto      INT           NOT NULL,
    fecha               DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    monto               DECIMAL(12,2) NOT NULL,
    motivo              VARCHAR(150)  NOT NULL,
    id_usuario_autoriza INT           NOT NULL,
    CONSTRAINT ck_modificacion_monto CHECK (monto <> 0),
    CONSTRAINT fk_modificacion_presupuesto FOREIGN KEY (id_presupuesto) REFERENCES presupuesto(id_presupuesto),
    CONSTRAINT fk_modificacion_usuario FOREIGN KEY (id_usuario_autoriza) REFERENCES usuario(id_persona)
);

CREATE TABLE asiento (
    id_asiento  INT AUTO_INCREMENT PRIMARY KEY,
    id_gestion  INT          NOT NULL,
    fecha       DATE         NOT NULL,
    tipo        VARCHAR(10)  NOT NULL,
    glosa       VARCHAR(200) NOT NULL,
    id_moneda   INT          NOT NULL DEFAULT 1,
    tipo_cambio DECIMAL(12,6) NOT NULL DEFAULT 1,
    id_centro   INT,
    id_objeto   INT,
    id_usuario  INT          NOT NULL,
    id_venta    INT,
    id_compra   INT,
    estado      VARCHAR(10)  NOT NULL DEFAULT 'REGISTRADO',
    CONSTRAINT uq_asiento_venta UNIQUE (id_venta),
    CONSTRAINT uq_asiento_compra UNIQUE (id_compra),
    CONSTRAINT ck_asiento_tipo CHECK (tipo IN ('INGRESO','EGRESO','TRASPASO','APERTURA','CIERRE')),
    CONSTRAINT ck_asiento_estado CHECK (estado IN ('REGISTRADO','ANULADO')),
    CONSTRAINT fk_asiento_gestion FOREIGN KEY (id_gestion) REFERENCES gestion_contable(id_gestion),
    CONSTRAINT fk_asiento_moneda FOREIGN KEY (id_moneda) REFERENCES moneda(id_moneda),
    CONSTRAINT fk_asiento_centro FOREIGN KEY (id_centro) REFERENCES centro_costo(id_centro),
    CONSTRAINT fk_asiento_objeto FOREIGN KEY (id_objeto) REFERENCES objeto_gasto(id_objeto),
    CONSTRAINT fk_asiento_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_persona),
    CONSTRAINT fk_asiento_venta FOREIGN KEY (id_venta) REFERENCES venta(id_venta),
    CONSTRAINT fk_asiento_compra FOREIGN KEY (id_compra) REFERENCES compra(id_compra)
);

CREATE TABLE asiento_detalle (
    id_detalle INT AUTO_INCREMENT PRIMARY KEY,
    id_asiento INT           NOT NULL,
    id_cuenta  INT           NOT NULL,
    debe       DECIMAL(14,2) NOT NULL DEFAULT 0,
    haber      DECIMAL(14,2) NOT NULL DEFAULT 0,
    CONSTRAINT ck_detalle_importe CHECK ((debe > 0 AND haber = 0) OR (haber > 0 AND debe = 0)),
    CONSTRAINT fk_detalle_asiento FOREIGN KEY (id_asiento) REFERENCES asiento(id_asiento),
    CONSTRAINT fk_detalle_cuenta FOREIGN KEY (id_cuenta) REFERENCES cuenta(id_cuenta)
);

CREATE VIEW v_stock_medicamento AS
SELECT t.*,
       CASE WHEN t.stock_total = 0 THEN 'SIN STOCK'
            WHEN t.stock_total < t.stock_minimo THEN 'BAJO'
            ELSE 'NORMAL' END AS estado_stock
FROM (
    SELECT m.id_medicamento, m.codigo, m.nombre_comercial, m.estado,
           c.nombre AS categoria, m.stock_minimo,
           COALESCE(SUM(CASE WHEN l.estado = 'VIGENTE' AND l.fecha_vencimiento >= CURDATE()
                             THEN l.stock_actual END), 0) AS stock_total
    FROM medicamento m
    JOIN categoria c ON c.id_categoria = m.id_categoria
    LEFT JOIN lote l ON l.id_medicamento = m.id_medicamento
    GROUP BY m.id_medicamento, m.codigo, m.nombre_comercial, m.estado, c.nombre, m.stock_minimo
) t;

CREATE VIEW v_alerta_vencimiento AS
SELECT l.id_lote, m.codigo, m.nombre_comercial, l.nro_lote, l.fecha_vencimiento, l.stock_actual,
       DATEDIFF(l.fecha_vencimiento, CURDATE()) AS dias_restantes,
       CASE WHEN l.fecha_vencimiento < CURDATE() THEN 'VENCIDO'
            WHEN DATEDIFF(l.fecha_vencimiento, CURDATE()) <= 30 THEN 'CRITICO'
            ELSE 'POR_VENCER' END AS nivel_alerta
FROM lote l
JOIN medicamento m ON m.id_medicamento = l.id_medicamento
WHERE l.stock_actual > 0
  AND l.fecha_vencimiento <= DATE_ADD(CURDATE(), INTERVAL 90 DAY);

CREATE VIEW v_alerta_stock_bajo AS
SELECT id_medicamento, codigo, nombre_comercial, categoria, stock_total, stock_minimo, estado_stock
FROM v_stock_medicamento
WHERE estado = 'ACTIVO' AND estado_stock IN ('BAJO','SIN STOCK');

CREATE VIEW v_detalle_ventas AS
SELECT v.id_venta, v.fecha_hora, v.metodo_pago, v.estado AS estado_venta,
       CONCAT(pu.nombres, ' ', pu.apellidos) AS vendedor,
       CONCAT(pc.nombres, ' ', pc.apellidos) AS cliente,
       m.codigo, m.nombre_comercial, l.nro_lote,
       dv.cantidad, dv.precio_unitario,
       (dv.cantidad * dv.precio_unitario) AS subtotal
FROM venta v
JOIN detalle_venta dv ON dv.id_venta = v.id_venta
JOIN lote l           ON l.id_lote = dv.id_lote
JOIN medicamento m    ON m.id_medicamento = l.id_medicamento
JOIN usuario u        ON u.id_persona = v.id_usuario
JOIN persona pu       ON pu.id_persona = u.id_persona
LEFT JOIN cliente c   ON c.id_persona = v.id_cliente
LEFT JOIN persona pc  ON pc.id_persona = c.id_persona;

CREATE VIEW v_asiento_cuadre AS
SELECT a.id_asiento, a.id_gestion, a.fecha, a.tipo, a.estado,
       SUM(d.debe) AS total_debe,
       SUM(d.haber) AS total_haber,
       SUM(d.debe) - SUM(d.haber) AS diferencia
FROM asiento a
INNER JOIN asiento_detalle d ON d.id_asiento = a.id_asiento
GROUP BY a.id_asiento, a.id_gestion, a.fecha, a.tipo, a.estado;
