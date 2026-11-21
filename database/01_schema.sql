-- =====================================================================
--  Ferretería Christopher - Script de creación de la base de datos
--  Motor: MySQL 8.x   |   Ejecutar en MySQL Workbench
-- =====================================================================
CREATE DATABASE IF NOT EXISTS ferreteria_cristopher_web
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ferreteria_cristopher_web;

-- ---------------------------------------------------------------------
--  ETAPA 1 (implementada): seguridad, inventario y proveedores
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS roles (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre  VARCHAR(30) NOT NULL UNIQUE          -- ROLE_ADMIN, ROLE_ALMACENERO, ROLE_VENDEDOR
);

CREATE TABLE IF NOT EXISTS usuarios (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre_completo  VARCHAR(100) NOT NULL,
    username         VARCHAR(50)  NOT NULL UNIQUE,
    password         VARCHAR(100) NOT NULL,      -- hash BCrypt
    email            VARCHAR(100),
    activo           TINYINT(1)   NOT NULL DEFAULT 1,
    rol_id           BIGINT       NOT NULL,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id) REFERENCES roles(id)
);

CREATE TABLE IF NOT EXISTS categorias (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre  VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS productos (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo         VARCHAR(20)   NOT NULL UNIQUE,
    nombre         VARCHAR(100)  NOT NULL,
    categoria_id   BIGINT        NOT NULL,
    unidad         VARCHAR(20)   NOT NULL,
    precio_compra  DECIMAL(10,2) NOT NULL DEFAULT 0,
    precio_venta   DECIMAL(10,2) NOT NULL DEFAULT 0,
    stock          INT           NOT NULL DEFAULT 0,
    stock_minimo   INT           NOT NULL DEFAULT 0,
    activo         TINYINT(1)    NOT NULL DEFAULT 1,
    CONSTRAINT fk_producto_categoria FOREIGN KEY (categoria_id) REFERENCES categorias(id),
    CONSTRAINT chk_stock_no_negativo CHECK (stock >= 0 AND stock_minimo >= 0)
);

CREATE TABLE IF NOT EXISTS proveedores (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    ruc           VARCHAR(11)  NOT NULL UNIQUE,
    razon_social  VARCHAR(120) NOT NULL,
    telefono      VARCHAR(15),
    email         VARCHAR(100),
    direccion     VARCHAR(150),
    activo        TINYINT(1)   NOT NULL DEFAULT 1
);

-- ---------------------------------------------------------------------
--  ETAPA 2 y 3 (siguientes avances): compras, ventas y proformas
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS clientes (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    tipo_documento    VARCHAR(10)  NOT NULL DEFAULT 'DNI',     -- DNI / RUC
    numero_documento  VARCHAR(11)  NOT NULL UNIQUE,
    nombre            VARCHAR(120) NOT NULL,
    telefono          VARCHAR(15),
    direccion         VARCHAR(150),
    activo            TINYINT(1)   NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS compras (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    proveedor_id  BIGINT        NOT NULL,
    usuario_id    BIGINT        NOT NULL,
    fecha         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total         DECIMAL(12,2) NOT NULL DEFAULT 0,
    estado        VARCHAR(20)   NOT NULL DEFAULT 'REGISTRADA',
    CONSTRAINT fk_compra_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedores(id),
    CONSTRAINT fk_compra_usuario   FOREIGN KEY (usuario_id)   REFERENCES usuarios(id)
);

CREATE TABLE IF NOT EXISTS detalle_compra (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    compra_id        BIGINT        NOT NULL,
    producto_id      BIGINT        NOT NULL,
    cantidad         INT           NOT NULL,
    precio_unitario  DECIMAL(10,2) NOT NULL,
    subtotal         DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_dcompra_compra   FOREIGN KEY (compra_id)   REFERENCES compras(id),
    CONSTRAINT fk_dcompra_producto FOREIGN KEY (producto_id) REFERENCES productos(id)
);

CREATE TABLE IF NOT EXISTS ventas (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    cliente_id        BIGINT NULL,
    usuario_id        BIGINT NOT NULL,
    fecha             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    tipo_comprobante  VARCHAR(20)   NOT NULL DEFAULT 'BOLETA',   -- BOLETA / FACTURA / NOTA_VENTA
    total             DECIMAL(12,2) NOT NULL DEFAULT 0,
    estado            VARCHAR(20)   NOT NULL DEFAULT 'EMITIDA',
    CONSTRAINT fk_venta_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id),
    CONSTRAINT fk_venta_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

CREATE TABLE IF NOT EXISTS detalle_venta (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    venta_id         BIGINT        NOT NULL,
    producto_id      BIGINT        NOT NULL,
    cantidad         INT           NOT NULL,
    precio_unitario  DECIMAL(10,2) NOT NULL,
    subtotal         DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_dventa_venta    FOREIGN KEY (venta_id)    REFERENCES ventas(id),
    CONSTRAINT fk_dventa_producto FOREIGN KEY (producto_id) REFERENCES productos(id)
);

CREATE TABLE IF NOT EXISTS proformas (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    cliente_id    BIGINT        NOT NULL,
    usuario_id    BIGINT        NOT NULL,
    fecha         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    vigencia_dias INT           NOT NULL DEFAULT 7,
    total         DECIMAL(12,2) NOT NULL DEFAULT 0,
    estado        VARCHAR(20)   NOT NULL DEFAULT 'PENDIENTE',
    CONSTRAINT fk_proforma_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id),
    CONSTRAINT fk_proforma_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

CREATE TABLE IF NOT EXISTS detalle_proforma (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    proforma_id      BIGINT        NOT NULL,
    producto_id      BIGINT        NOT NULL,
    cantidad         INT           NOT NULL,
    precio_unitario  DECIMAL(10,2) NOT NULL,
    subtotal         DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_dprof_proforma FOREIGN KEY (proforma_id) REFERENCES proformas(id),
    CONSTRAINT fk_dprof_producto FOREIGN KEY (producto_id) REFERENCES productos(id)
);
