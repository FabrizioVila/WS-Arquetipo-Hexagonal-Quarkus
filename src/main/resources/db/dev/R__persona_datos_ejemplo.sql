-- Solo se carga en el perfil dev. IGNORE permite repetirla sin duplicar
INSERT IGNORE INTO persona
    (codigo_tipo_documento, numero_documento, nombres, primer_apellido, segundo_apellido, fecha_nacimiento,
     correo, telefono, fecha_creacion, fecha_actualizacion)
VALUES
    ('DNI', '45678912', 'María Elena', 'Quispe', 'Rojas', '1990-05-14',
     'maria.quispe@example.com', '+51987654321', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('CE', 'AB1234567', 'Joaquín', 'Benítez', NULL, '1978-01-30',
     NULL, NULL, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('PASAPORTE', 'XK204817', 'Lucas', 'Ferreira', NULL, '1985-11-02',
     'lucas.ferreira@example.com', NULL, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));
