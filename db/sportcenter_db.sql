CREATE
DATABASE IF NOT EXISTS sportcenter_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE
sportcenter_db;
CREATE TABLE IF NOT EXISTS cliente
(
    rut
    VARCHAR
(
    12
) PRIMARY KEY,nombre VARCHAR
(
    100
) NOT NULL,telefono CHAR
(
    9
) NOT NULL,correo VARCHAR
(
    120
) NOT NULL);
CREATE TABLE IF NOT EXISTS cancha
(
    codigo
    VARCHAR
(
    10
) PRIMARY KEY,tipo ENUM
(
    'Fútbol',
    'Tenis'
) NOT NULL,modalidad VARCHAR
(
    20
) NOT NULL,superficie VARCHAR
(
    30
) NOT NULL);
CREATE TABLE IF NOT EXISTS reserva
(
    id
    INT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    codigo
    VARCHAR
(
    12
) UNIQUE,fecha DATE NOT NULL,hora_inicio TIME NOT NULL,
    estado ENUM
(
    'SOLICITADA',
    'CONFIRMADA',
    'ANULADA',
    'REALIZADA'
) NOT NULL DEFAULT 'SOLICITADA',
    modalidad VARCHAR
(
    20
) NOT NULL,superficie VARCHAR
(
    30
) NOT NULL,duracion_horas TINYINT NOT NULL DEFAULT 1,creada_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    rut_cliente VARCHAR
(
    12
) NOT NULL,codigo_cancha VARCHAR
(
    10
) NOT NULL,
    cancha_activa VARCHAR
(
    10
) GENERATED ALWAYS AS
(
    CASE
    WHEN
    estado
    IN
(
    'SOLICITADA',
    'CONFIRMADA'
) THEN codigo_cancha ELSE NULL END) STORED,
    fecha_activa DATE GENERATED ALWAYS AS
(
    CASE
    WHEN
    estado
    IN
(
    'SOLICITADA',
    'CONFIRMADA'
) THEN fecha ELSE NULL END) STORED,
    hora_activa TIME GENERATED ALWAYS AS
(
    CASE
    WHEN
    estado
    IN
(
    'SOLICITADA',
    'CONFIRMADA'
) THEN hora_inicio ELSE NULL END) STORED,
    CONSTRAINT fk_reserva_cliente FOREIGN KEY
(
    rut_cliente
) REFERENCES cliente
(
    rut
), CONSTRAINT fk_reserva_cancha FOREIGN KEY
(
    codigo_cancha
) REFERENCES cancha
(
    codigo
),
    UNIQUE KEY uq_reserva_hora_activa
(
    cancha_activa,
    fecha_activa,
    hora_activa
), INDEX idx_reserva_cliente
(
    rut_cliente
), INDEX idx_reserva_fecha
(
    fecha,
    hora_inicio
));
CREATE TABLE IF NOT EXISTS bloqueo
(
    id
    INT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    codigo_cancha
    VARCHAR
(
    10
) NOT NULL,fecha DATE NOT NULL,hora_inicio TIME NOT NULL,motivo VARCHAR
(
    120
) NOT NULL,
    CONSTRAINT fk_bloqueo_cancha FOREIGN KEY
(
    codigo_cancha
) REFERENCES cancha
(
    codigo
), CONSTRAINT uq_bloqueo_cancha_hora UNIQUE
(
    codigo_cancha,
    fecha,
    hora_inicio
));
INSERT INTO cancha(codigo, tipo, modalidad, superficie)
VALUES ('FUT-01', 'Fútbol', 'Fútbol 7', 'Pasto sintético'),
       ('FUT-02', 'Fútbol', 'Fútbol 5', 'Cemento'),
       ('TEN-01', 'Tenis', 'Tenis', 'Arcilla'),
       ('TEN-02', 'Tenis', 'Tenis', 'Cemento') ON DUPLICATE KEY
UPDATE tipo=
VALUES (tipo), modalidad=
VALUES (modalidad), superficie=
VALUES (superficie);