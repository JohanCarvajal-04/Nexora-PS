-- Tipos de consulta (RF-08). Sin ellos no se puede definir la duración por médico.
-- Quien ya cargó BD/datos_prueba.sql los tiene; por eso no falla si existen.
INSERT INTO nexora.tipo_consulta (nombre) VALUES ('Primera consulta'), ('Seguimiento')
ON CONFLICT (nombre) DO NOTHING;
