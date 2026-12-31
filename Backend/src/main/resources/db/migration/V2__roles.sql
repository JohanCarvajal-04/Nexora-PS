-- Roles del personal (RF-02). El paciente no tiene cuenta.
INSERT INTO nexora.rol (nombre, descripcion) VALUES
    ('Administrador', 'Gestiona cuentas, médicos, horarios, excepciones y reportes.'),
    ('Recepcionista', 'Gestiona pacientes, citas y alertas.'),
    ('Médico', 'Consulta su agenda y registra la asistencia de sus citas.');
