-- Tipos de identificación que acepta la API (RF-04, ED-08). Hasta ahora la base admitía cualquier texto.
ALTER TABLE nexora.paciente ADD CONSTRAINT ck_paciente_tipo_identificacion
    CHECK (tipo_identificacion IN ('Cedula', 'Pasaporte', 'Otro'));
