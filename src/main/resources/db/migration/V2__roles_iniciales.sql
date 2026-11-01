-- V2: roles que el sistema necesita para registrar usuarios.
-- Ningún código de la aplicación los crea; sin estas filas el registro falla.
-- AuthService y PacienteService buscan estos nombres exactos con findByNombreRol.

INSERT INTO rol (nombre_rol, descripcion) VALUES
    ('ADMIN', 'Administrador del sistema'),
    ('FISIOTERAPEUTA', 'Fisioterapeuta de la clínica'),
    ('PACIENTE', 'Paciente de la clínica');
