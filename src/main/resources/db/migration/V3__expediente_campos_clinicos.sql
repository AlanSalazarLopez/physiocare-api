-- B2: campos clínicos del expediente.
-- Todas las columnas admiten NULL: el expediente nace vacío al registrar al
-- paciente; la obligatoriedad se exige en el PUT, no en la base de datos.
ALTER TABLE expediente_clinico RENAME COLUMN diagnostico_inicial TO diagnostico;

ALTER TABLE expediente_clinico ADD COLUMN fecha_atencion              DATE;
ALTER TABLE expediente_clinico ADD COLUMN antecedentes_no_patologicos TEXT;
ALTER TABLE expediente_clinico ADD COLUMN motivo_consulta             TEXT;
ALTER TABLE expediente_clinico ADD COLUMN pronostico                  TEXT;
