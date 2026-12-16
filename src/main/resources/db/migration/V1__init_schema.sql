-- =============================================================================
-- V1__init_schema.sql
-- Esquema inicial del sistema de lectura de medidores (Offline-First + GPS)
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Función reutilizable para actualizar updated_at automáticamente
CREATE OR REPLACE FUNCTION fn_set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- 1. Usuarios (Administradores y Lecturadores)
CREATE TABLE usuarios (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre        VARCHAR(120) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    rol           VARCHAR(20)  NOT NULL,
    activo        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_usuarios_email UNIQUE (email),
    CONSTRAINT chk_usuarios_rol CHECK (rol IN ('ADMIN', 'LECTURADOR'))
);

CREATE TRIGGER trg_usuarios_updated_at
    BEFORE UPDATE ON usuarios
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

-- 2. Padrón de Clientes
CREATE TABLE clientes (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    codigo_cliente      VARCHAR(30)  NOT NULL,
    nombre_completo     VARCHAR(150) NOT NULL,
    documento_identidad VARCHAR(30),
    telefono            VARCHAR(30),
    direccion           TEXT         NOT NULL,
    referencia          TEXT,
    activo              BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_clientes_codigo UNIQUE (codigo_cliente)
);

CREATE INDEX idx_clientes_nombre ON clientes (nombre_completo);
CREATE INDEX idx_clientes_activo ON clientes (activo);

CREATE TRIGGER trg_clientes_updated_at
    BEFORE UPDATE ON clientes
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

-- 3. Medidores asociados a cada Cliente
CREATE TABLE medidores (
    id                    UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    cliente_id            UUID          NOT NULL REFERENCES clientes(id) ON DELETE RESTRICT,
    numero_serie          VARCHAR(50)   NOT NULL,
    ubicacion_medidor     VARCHAR(150),
    lectura_inicial       NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    ultima_lectura        NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    fecha_ultima_lectura  TIMESTAMPTZ,
    latitud               NUMERIC(9,6),
    longitud              NUMERIC(9,6),
    precision_ubicacion_m NUMERIC(6,2),
    ubicacion_verificada  BOOLEAN       NOT NULL DEFAULT FALSE,
    estado                VARCHAR(20)   NOT NULL DEFAULT 'ACTIVO',
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_medidores_serie UNIQUE (numero_serie),
    CONSTRAINT chk_medidores_lectura_inicial CHECK (lectura_inicial >= 0),
    CONSTRAINT chk_medidores_ultima_lectura  CHECK (ultima_lectura >= 0),
    CONSTRAINT chk_medidores_latitud         CHECK (latitud IS NULL OR latitud BETWEEN -90 AND 90),
    CONSTRAINT chk_medidores_longitud        CHECK (longitud IS NULL OR longitud BETWEEN -180 AND 180),
    CONSTRAINT chk_medidores_precision       CHECK (precision_ubicacion_m IS NULL OR precision_ubicacion_m >= 0),
    CONSTRAINT chk_medidores_estado          CHECK (estado IN ('ACTIVO', 'INACTIVO', 'AVERIADO'))
);

CREATE INDEX idx_medidores_cliente ON medidores (cliente_id);
CREATE INDEX idx_medidores_estado  ON medidores (estado);
CREATE INDEX idx_medidores_geo     ON medidores (latitud, longitud)
    WHERE latitud IS NOT NULL AND longitud IS NOT NULL;

CREATE TRIGGER trg_medidores_updated_at
    BEFORE UPDATE ON medidores
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

-- 4. Períodos Mensuales (ej: 2026-12)
CREATE TABLE periodos (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    anio         INTEGER     NOT NULL,
    mes          INTEGER     NOT NULL,
    fecha_inicio DATE        NOT NULL,
    fecha_fin    DATE        NOT NULL,
    estado       VARCHAR(20) NOT NULL DEFAULT 'ABIERTO',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_periodos_anio_mes UNIQUE (anio, mes),
    CONSTRAINT chk_periodos_anio    CHECK (anio BETWEEN 2020 AND 2100),
    CONSTRAINT chk_periodos_mes     CHECK (mes BETWEEN 1 AND 12),
    CONSTRAINT chk_periodos_fechas  CHECK (fecha_fin >= fecha_inicio),
    CONSTRAINT chk_periodos_estado  CHECK (estado IN ('ABIERTO', 'CERRADO'))
);

-- 5. Rutas asignadas a un Lecturador en un Período
CREATE TABLE rutas (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    periodo_id       UUID         NOT NULL REFERENCES periodos(id) ON DELETE RESTRICT,
    lecturador_id    UUID         NOT NULL REFERENCES usuarios(id) ON DELETE RESTRICT,
    asignado_por_id  UUID         NOT NULL REFERENCES usuarios(id) ON DELETE RESTRICT,
    nombre           VARCHAR(100) NOT NULL,
    estado           VARCHAR(20)  NOT NULL DEFAULT 'ASIGNADA',
    fecha_asignacion TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_rutas_estado CHECK (estado IN ('ASIGNADA', 'EN_PROGRESO', 'COMPLETADA'))
);

CREATE INDEX idx_rutas_lecturador_periodo ON rutas (lecturador_id, periodo_id);
CREATE INDEX idx_rutas_periodo            ON rutas (periodo_id);

CREATE TRIGGER trg_rutas_updated_at
    BEFORE UPDATE ON rutas
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

-- 6. Detalle de Medidores asignados a una Ruta
CREATE TABLE ruta_medidores (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    ruta_id      UUID        NOT NULL REFERENCES rutas(id) ON DELETE CASCADE,
    periodo_id   UUID        NOT NULL REFERENCES periodos(id) ON DELETE RESTRICT,
    medidor_id   UUID        NOT NULL REFERENCES medidores(id) ON DELETE RESTRICT,
    orden_visita INTEGER     NOT NULL DEFAULT 1,
    estado       VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    CONSTRAINT uq_ruta_medidores_periodo_medidor UNIQUE (periodo_id, medidor_id),
    CONSTRAINT chk_ruta_medidores_orden          CHECK (orden_visita >= 1),
    CONSTRAINT chk_ruta_medidores_estado         CHECK (estado IN ('PENDIENTE', 'LEIDO', 'CON_INCIDENCIA'))
);

CREATE INDEX idx_ruta_medidores_ruta_orden ON ruta_medidores (ruta_id, orden_visita);

-- 7. Lecturas Mensuales (Historial mes a mes + Sincronización Offline + GPS)
CREATE TABLE lecturas (
    -- UUID generado desde el dispositivo Flutter para idempotencia total
    id                        UUID          PRIMARY KEY,
    medidor_id                UUID          NOT NULL REFERENCES medidores(id) ON DELETE RESTRICT,
    periodo_id                UUID          NOT NULL REFERENCES periodos(id) ON DELETE RESTRICT,
    ruta_medidor_id           UUID          REFERENCES ruta_medidores(id) ON DELETE SET NULL,
    lecturador_id             UUID          NOT NULL REFERENCES usuarios(id) ON DELETE RESTRICT,
    lectura_anterior          NUMERIC(12,2) NOT NULL,
    lectura_actual            NUMERIC(12,2),
    consumo_m3                NUMERIC(12,2),
    tipo_incidencia           VARCHAR(30)   NOT NULL DEFAULT 'NINGUNA',
    observaciones             TEXT,
    latitud_captura           NUMERIC(9,6)  NOT NULL,
    longitud_captura          NUMERIC(9,6)  NOT NULL,
    precision_gps_m           NUMERIC(6,2),
    distancia_medidor_m       NUMERIC(8,2),
    fecha_lectura_dispositivo TIMESTAMPTZ   NOT NULL,
    fecha_sincronizacion      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_lecturas_medidor_periodo UNIQUE (medidor_id, periodo_id),
    CONSTRAINT chk_lecturas_anterior       CHECK (lectura_anterior >= 0),
    CONSTRAINT chk_lecturas_actual         CHECK (lectura_actual IS NULL OR lectura_actual >= 0),
    CONSTRAINT chk_lecturas_latitud        CHECK (latitud_captura BETWEEN -90 AND 90),
    CONSTRAINT chk_lecturas_longitud       CHECK (longitud_captura BETWEEN -180 AND 180),
    CONSTRAINT chk_lecturas_precision      CHECK (precision_gps_m IS NULL OR precision_gps_m >= 0),
    CONSTRAINT chk_lecturas_distancia      CHECK (distancia_medidor_m IS NULL OR distancia_medidor_m >= 0),
    CONSTRAINT chk_lecturas_incidencia     CHECK (
        tipo_incidencia IN ('NINGUNA', 'CASA_CERRADA', 'MEDIDOR_DANADO', 'MEDIDOR_ILEGIBLE', 'SIN_ACCESO')
    ),
    CONSTRAINT chk_lecturas_consumo_valido CHECK (
        tipo_incidencia <> 'NINGUNA'
        OR (lectura_actual IS NOT NULL AND consumo_m3 IS NOT NULL AND consumo_m3 >= 0)
    )
);

CREATE INDEX idx_lecturas_periodo        ON lecturas (periodo_id);
CREATE INDEX idx_lecturas_lecturador     ON lecturas (lecturador_id);
CREATE INDEX idx_lecturas_medidor_fecha  ON lecturas (medidor_id, fecha_lectura_dispositivo DESC);
