-- La intercalación ignora mayúsculas y tildes en las búsquedas y en la restricción única
CREATE TABLE persona (
    id_persona            BIGINT       NOT NULL AUTO_INCREMENT,
    codigo_tipo_documento VARCHAR(10)  NOT NULL,
    numero_documento      VARCHAR(12)  NOT NULL,
    nombres               VARCHAR(100) NOT NULL,
    primer_apellido       VARCHAR(100) NOT NULL,
    segundo_apellido      VARCHAR(100) NULL,
    fecha_nacimiento      DATE         NOT NULL,
    correo                VARCHAR(150) NULL,
    telefono              VARCHAR(16)  NULL,
    activo                BOOLEAN      NOT NULL DEFAULT TRUE,
    version               BIGINT       NOT NULL DEFAULT 0,
    fecha_creacion        DATETIME(6)  NOT NULL,
    fecha_actualizacion   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id_persona),
    CONSTRAINT uk_persona_documento UNIQUE (codigo_tipo_documento, numero_documento),
    CONSTRAINT ck_persona_tipo_documento CHECK (codigo_tipo_documento IN ('DNI', 'CE', 'PASAPORTE'))
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_uca1400_ai_ci;
