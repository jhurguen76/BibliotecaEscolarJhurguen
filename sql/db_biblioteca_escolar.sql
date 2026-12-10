-- ============================================================================
-- Sistema de Gestión de Biblioteca Escolar
-- Script de Base de Datos MySQL (XAMPP / MariaDB / MySQL 8+)
-- Autor: Chanez Aranibar Jhurguen Carlos
-- Materia: Programación II — UCB, Gestión 2026
-- ============================================================================

SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

DROP DATABASE IF EXISTS db_biblioteca_escolar;

CREATE DATABASE db_biblioteca_escolar
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE db_biblioteca_escolar;

-- ----------------------------------------------------------------------------
-- 1. Tabla: libros (baja lógica mediante columna activo)
-- ----------------------------------------------------------------------------
CREATE TABLE libros (
    id_libro         INT AUTO_INCREMENT PRIMARY KEY,
    isbn             VARCHAR(25)  NOT NULL,
    titulo           VARCHAR(140) NOT NULL,
    autor            VARCHAR(100) NOT NULL,
    categoria        VARCHAR(60)  NOT NULL,
    stock_disponible INT          NOT NULL,
    activo           TINYINT(1)   NOT NULL DEFAULT 1,
    CONSTRAINT uq_libros_isbn UNIQUE (isbn),
    CONSTRAINT chk_libros_stock CHECK (stock_disponible >= 0),
    CONSTRAINT chk_libros_activo CHECK (activo IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. Tabla: socios (herencia en tabla única: ESTUDIANTE y DOCENTE)
-- ----------------------------------------------------------------------------
CREATE TABLE socios (
    id_socio        INT AUTO_INCREMENT PRIMARY KEY,
    ci              VARCHAR(25)  NOT NULL,
    nombre_completo VARCHAR(100) NOT NULL,
    telefono        VARCHAR(20)  NOT NULL,
    estado_activo   TINYINT(1)   NOT NULL DEFAULT 1,
    tipo_socio      ENUM('ESTUDIANTE', 'DOCENTE') NOT NULL,
    rude            VARCHAR(25)  NULL,
    curso           VARCHAR(40)  NULL,
    paralelo        VARCHAR(10)  NULL,
    item            VARCHAR(25)  NULL,
    especialidad    VARCHAR(60)  NULL,
    CONSTRAINT uq_socios_ci UNIQUE (ci),
    CONSTRAINT uq_socios_rude UNIQUE (rude),
    CONSTRAINT uq_socios_item UNIQUE (item),
    CONSTRAINT chk_socios_estado CHECK (estado_activo IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. Tabla: prestamos
-- ----------------------------------------------------------------------------
CREATE TABLE prestamos (
    id_prestamo               INT AUTO_INCREMENT PRIMARY KEY,
    id_socio                  INT NOT NULL,
    fecha_prestamo            DATE NOT NULL,
    fecha_devolucion_prevista DATE NOT NULL,
    estado                    ENUM('ACTIVO', 'DEVUELTO') NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT fk_prestamos_socio FOREIGN KEY (id_socio)
        REFERENCES socios (id_socio)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT chk_prestamos_fechas CHECK (fecha_devolucion_prevista >= fecha_prestamo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. Tabla: detalle_prestamo
-- ----------------------------------------------------------------------------
CREATE TABLE detalle_prestamo (
    id_detalle  INT AUTO_INCREMENT PRIMARY KEY,
    id_prestamo INT NOT NULL,
    id_libro    INT NOT NULL,
    cantidad    INT NOT NULL,
    CONSTRAINT fk_detalle_prestamo FOREIGN KEY (id_prestamo)
        REFERENCES prestamos (id_prestamo)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_detalle_libro FOREIGN KEY (id_libro)
        REFERENCES libros (id_libro)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT uq_detalle_prestamo_libro UNIQUE (id_prestamo, id_libro),
    CONSTRAINT chk_detalle_cantidad CHECK (cantidad > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. Tabla: devoluciones (relación 1 a 1 con prestamos)
-- ----------------------------------------------------------------------------
CREATE TABLE devoluciones (
    id_devolucion      INT AUTO_INCREMENT PRIMARY KEY,
    id_prestamo        INT NOT NULL,
    fecha_entrega_real DATE NOT NULL,
    observaciones      VARCHAR(300) NOT NULL DEFAULT '',
    CONSTRAINT uq_devoluciones_prestamo UNIQUE (id_prestamo),
    CONSTRAINT fk_devoluciones_prestamo FOREIGN KEY (id_prestamo)
        REFERENCES prestamos (id_prestamo)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. Tabla: multas (relación 1 a 1 opcional con devoluciones)
-- ----------------------------------------------------------------------------
CREATE TABLE multas (
    id_multa         INT AUTO_INCREMENT PRIMARY KEY,
    id_devolucion    INT NOT NULL,
    dias_retraso     INT NOT NULL,
    monto_total      DECIMAL(10, 2) NOT NULL,
    pagada           TINYINT(1) NOT NULL DEFAULT 0,
    tipo_calculo     ENUM('ESTANDAR', 'EXONERADA') NOT NULL,
    detalle_calculo  VARCHAR(200) NOT NULL,
    tarifa_por_dia   DECIMAL(10, 2) NULL,
    fecha_generacion DATE NOT NULL,
    fecha_pago       DATE NULL,
    CONSTRAINT uq_multas_devolucion UNIQUE (id_devolucion),
    CONSTRAINT fk_multas_devolucion FOREIGN KEY (id_devolucion)
        REFERENCES devoluciones (id_devolucion)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT chk_multas_dias CHECK (dias_retraso >= 0),
    CONSTRAINT chk_multas_monto CHECK (monto_total >= 0),
    CONSTRAINT chk_multas_pagada CHECK (pagada IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- DATOS DE PRUEBA INICIALES (consistentes con stock y fechas dinámicas)
-- ============================================================================

-- 12 libros escolares (los libros 2, 3, 8 y 9 ya reflejan -1 por préstamos activos #3 y #4)
INSERT INTO libros (id_libro, isbn, titulo, autor, categoria, stock_disponible, activo) VALUES
(1,  '978-84-376-0494-7', 'Cien años de soledad',               'Gabriel García Márquez', 'Literatura',           5, 1),
(2,  '978-99905-1-002-9', 'Raza de bronce',                     'Alcides Arguedas',       'Literatura Boliviana', 3, 1),
(3,  '978-99905-1-003-6', 'Juan de la Rosa',                    'Nataniel Aguirre',       'Literatura Boliviana', 3, 1),
(4,  '978-84-206-3311-4', 'Don Quijote de la Mancha',           'Miguel de Cervantes',    'Literatura',           3, 1),
(5,  '978-970-26-0775-5', 'Álgebra',                            'Aurelio Baldor',         'Matemáticas',          6, 1),
(6,  '978-607-15-0912-3', 'Física Universitaria',               'Francis Sears',          'Física',               4, 1),
(7,  '978-84-291-7206-5', 'Química General',                    'Raymond Chang',          'Química',              4, 1),
(8,  '978-99905-1-008-1', 'Historia de Bolivia',                'Carlos Mesa Gisbert',    'Historia',             4, 1),
(9,  '978-84-415-3915-0', 'Fundamentos de Programación en Java','Luis Joyanes Aguilar',   'Informática',          4, 1),
(10, '978-84-9838-149-8', 'El principito',                      'Antoine de Saint-Exupéry','Literatura Juvenil',  6, 1),
(11, '978-84-7888-445-2', 'Biología Celular y Molecular',       'Gerald Karp',            'Biología',             3, 1),
(12, '978-99905-1-012-8', 'Geografía de Bolivia',               'Ismael Montes de Oca',   'Geografía',            4, 1);

-- 4 estudiantes y 2 docentes
INSERT INTO socios (id_socio, ci, nombre_completo, telefono, estado_activo, tipo_socio, rude, curso, paralelo, item, especialidad) VALUES
(1, '9845120 LP',  'Camila Vargas Mendoza',    '71234561', 1, 'ESTUDIANTE', '807300412018001', '6to de Secundaria', 'A', NULL,          NULL),
(2, '9912456 LP',  'Mateo Quispe Condori',     '72345672', 1, 'ESTUDIANTE', '807300412018002', '5to de Secundaria', 'B', NULL,          NULL),
(3, '10234581 LP', 'Valentina Rojas Paredes',  '73456783', 1, 'ESTUDIANTE', '807300412018003', '4to de Secundaria', 'A', NULL,          NULL),
(4, '10456712 LP', 'Sebastián Morales Flores', '74567894', 1, 'ESTUDIANTE', '807300412018004', '6to de Secundaria', 'B', NULL,          NULL),
(5, '4823190 LP',  'Patricia Aramayo Siles',   '76543210', 1, 'DOCENTE',    NULL,              NULL,                NULL,'DOC-2026-01', 'Literatura y Lenguaje'),
(6, '5129834 LP',  'Roberto Alarcón Torrez',   '77654321', 1, 'DOCENTE',    NULL,              NULL,                NULL,'DOC-2026-02', 'Matemáticas y Física');

-- 5 préstamos de prueba:
-- #1: devuelto a tiempo (sin multa)
-- #2: devuelto con 4 días de retraso y multa pendiente (Bs. 10.00)
-- #3: ACTIVO VENCIDO (listo para probar devolución con multa estándar o exonerada)
-- #4: ACTIVO VIGENTE (docente)
-- #5: devuelto a tiempo (docente, enriquece el ranking de libros solicitados)
INSERT INTO prestamos (id_prestamo, id_socio, fecha_prestamo, fecha_devolucion_prevista, estado) VALUES
(1, 1, DATE_SUB(CURDATE(), INTERVAL 22 DAY), DATE_SUB(CURDATE(), INTERVAL 15 DAY), 'DEVUELTO'),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 18 DAY), DATE_SUB(CURDATE(), INTERVAL 11 DAY), 'DEVUELTO'),
(3, 3, DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY),  'ACTIVO'),
(4, 5, DATE_SUB(CURDATE(), INTERVAL 2 DAY),  DATE_ADD(CURDATE(), INTERVAL 6 DAY),  'ACTIVO'),
(5, 6, DATE_SUB(CURDATE(), INTERVAL 10 DAY), DATE_SUB(CURDATE(), INTERVAL 3 DAY),  'DEVUELTO');

INSERT INTO detalle_prestamo (id_detalle, id_prestamo, id_libro, cantidad) VALUES
(1,  1, 1,  1),
(2,  1, 10, 1),
(3,  2, 5,  1),
(4,  2, 6,  1),
(5,  3, 2,  1),
(6,  3, 8,  1),
(7,  4, 3,  1),
(8,  4, 9,  1),
(9,  5, 5,  2),
(10, 5, 9,  1);

INSERT INTO devoluciones (id_devolucion, id_prestamo, fecha_entrega_real, observaciones) VALUES
(1, 1, DATE_SUB(CURDATE(), INTERVAL 16 DAY), 'Ejemplares devueltos en excelente estado.'),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 7 DAY),  'Entrega con retraso de 4 días; libros completos.'),
(3, 5, DATE_SUB(CURDATE(), INTERVAL 4 DAY),  'Devuelto a tiempo por el docente.');

INSERT INTO multas (id_multa, id_devolucion, dias_retraso, monto_total, pagada, tipo_calculo, detalle_calculo, tarifa_por_dia, fecha_generacion, fecha_pago) VALUES
(1, 2, 4, 10.00, 0, 'ESTANDAR', 'Tarifa Bs. 2.50 / día', 2.50, DATE_SUB(CURDATE(), INTERVAL 7 DAY), NULL);
