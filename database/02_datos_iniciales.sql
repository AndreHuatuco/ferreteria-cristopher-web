-- =====================================================================
--  Datos iniciales de ejemplo (DML). Ejecutar DESPUÉS de 01_schema.sql
--  Los usuarios (admin, almacen, vendedor) los crea la aplicación al
--  iniciar, porque sus contraseñas se cifran con BCrypt.
-- =====================================================================
USE ferreteria_cristopher_web;

INSERT IGNORE INTO roles (nombre) VALUES ('ROLE_ADMIN'), ('ROLE_ALMACENERO'), ('ROLE_VENDEDOR');

INSERT IGNORE INTO categorias (nombre) VALUES
 ('Herramientas'), ('Materiales de construcción'), ('Electricidad'),
 ('Plomería'), ('Pintura'), ('Ferretería general');

-- Proveedores de ejemplo (datos ficticios)
INSERT IGNORE INTO proveedores (ruc, razon_social, telefono, email, direccion) VALUES
 ('20100000011', 'Distribuidora Andina S.A.C.', '064123456', 'ventas@andina.example', 'Av. Real 123, Huancayo'),
 ('20100000022', 'Aceros y Cementos del Centro E.I.R.L.', '064234567', 'contacto@aceros.example', 'Jr. Lima 456, Huancayo'),
 ('20100000033', 'Electro Perú S.R.L.', '987654321', 'info@electroperu.example', 'Av. Ferrocarril 789, Huancayo');

-- Productos de ejemplo
INSERT IGNORE INTO productos (codigo, nombre, categoria_id, unidad, precio_compra, precio_venta, stock, stock_minimo) VALUES
 ('FER-001', 'Martillo de acero 16 oz',    (SELECT id FROM categorias WHERE nombre='Herramientas'),               'Unidad',   18.00,  25.00, 30,  5),
 ('FER-002', 'Alicate universal 8"',       (SELECT id FROM categorias WHERE nombre='Herramientas'),               'Unidad',   15.00,  22.00,  4,  6),
 ('FER-003', 'Cemento Sol 42.5 kg',        (SELECT id FROM categorias WHERE nombre='Materiales de construcción'), 'Bolsa',    24.50,  29.90, 120, 30),
 ('FER-004', 'Cable eléctrico 2.5 mm',     (SELECT id FROM categorias WHERE nombre='Electricidad'),               'Metro',     1.80,   2.80, 300, 50),
 ('FER-005', 'Tubo PVC 1/2" x 5 m',        (SELECT id FROM categorias WHERE nombre='Plomería'),                   'Unidad',    6.00,   9.50,  3,  8),
 ('FER-006', 'Pintura látex blanco 1 gal', (SELECT id FROM categorias WHERE nombre='Pintura'),                    'Galón',    38.00,  49.90, 15,  5);
