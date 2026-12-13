-- =====================================================================
-- Datos de prueba para DESARROLLO. Requiere 01_estructura.sql y 02_datos_iniciales.sql.
--
-- Todos los profesores tienen la contraseña:  profesor123
-- (el hash BCrypt de abajo es de esa contraseña). El administrador
-- admin@guardia.local no se crea aquí: lo crea el backend al arrancar
-- con GUARDIA_ADMIN_PASSWORD.
--
-- Diseño del horario:
--   - 4 franjas al día: 09:00, 10:00, 11:30 y 12:30 (recreo 11:00-11:30).
--   - En cada franja, 6 profesores dan clase a los 6 grupos y 2 quedan
--     libres con una disponibilidad de tipo 'Guardia' en esa franja.
--     Así cualquier clase tiene 2 candidatos para cubrirla.
--   - La pareja libre va rotando por días y franjas.
--
-- Las ausencias usan fechas relativas al día en que se carga el script
-- (la semana que viene), para que siempre caigan en día lectivo y futuro.
-- =====================================================================

USE guardia_java;

-- Grupos (creados en 02_datos_iniciales.sql)
SET @g1A = (SELECT id FROM grupos WHERE nombre = '1A');
SET @g2A = (SELECT id FROM grupos WHERE nombre = '2A');
SET @g3A = (SELECT id FROM grupos WHERE nombre = '3A');
SET @g4A = (SELECT id FROM grupos WHERE nombre = '4A');
SET @g5A = (SELECT id FROM grupos WHERE nombre = '5A');
SET @g6A = (SELECT id FROM grupos WHERE nombre = '6A');

-- ---------------------------------------------------------------------
-- Profesores: un usuario con rol PROFESOR + su fila en profesores
-- ---------------------------------------------------------------------
SET @hash = '$2a$10$6hkO3jPRK8GRxbXKWgFckuNgcRCbVlhCscQaXsXiPfoUO5mG3Qg3C'; -- profesor123

-- Ana García López (Matemáticas)
INSERT INTO usuarios (nombre, apellidos, email, password, rol, activo)
VALUES ('Ana', 'García López', 'ana.garcia@guardia.local', @hash, 'PROFESOR', TRUE);
INSERT INTO profesores (usuario_id) VALUES (LAST_INSERT_ID());
SET @pMates = LAST_INSERT_ID();

-- Javier Martín Ruiz (Lengua)
INSERT INTO usuarios (nombre, apellidos, email, password, rol, activo)
VALUES ('Javier', 'Martín Ruiz', 'javier.martin@guardia.local', @hash, 'PROFESOR', TRUE);
INSERT INTO profesores (usuario_id) VALUES (LAST_INSERT_ID());
SET @pLengua = LAST_INSERT_ID();

-- Laura Sánchez Pérez (Inglés)
INSERT INTO usuarios (nombre, apellidos, email, password, rol, activo)
VALUES ('Laura', 'Sánchez Pérez', 'laura.sanchez@guardia.local', @hash, 'PROFESOR', TRUE);
INSERT INTO profesores (usuario_id) VALUES (LAST_INSERT_ID());
SET @pIngles = LAST_INSERT_ID();

-- David Fernández Gómez (Ciencias Naturales)
INSERT INTO usuarios (nombre, apellidos, email, password, rol, activo)
VALUES ('David', 'Fernández Gómez', 'david.fernandez@guardia.local', @hash, 'PROFESOR', TRUE);
INSERT INTO profesores (usuario_id) VALUES (LAST_INSERT_ID());
SET @pNaturales = LAST_INSERT_ID();

-- Marta Romero Díaz (Ciencias Sociales)
INSERT INTO usuarios (nombre, apellidos, email, password, rol, activo)
VALUES ('Marta', 'Romero Díaz', 'marta.romero@guardia.local', @hash, 'PROFESOR', TRUE);
INSERT INTO profesores (usuario_id) VALUES (LAST_INSERT_ID());
SET @pSociales = LAST_INSERT_ID();

-- Pablo Navarro Torres (Educación Física)
INSERT INTO usuarios (nombre, apellidos, email, password, rol, activo)
VALUES ('Pablo', 'Navarro Torres', 'pablo.navarro@guardia.local', @hash, 'PROFESOR', TRUE);
INSERT INTO profesores (usuario_id) VALUES (LAST_INSERT_ID());
SET @pEF = LAST_INSERT_ID();

-- Elena Jiménez Moreno (Música)
INSERT INTO usuarios (nombre, apellidos, email, password, rol, activo)
VALUES ('Elena', 'Jiménez Moreno', 'elena.jimenez@guardia.local', @hash, 'PROFESOR', TRUE);
INSERT INTO profesores (usuario_id) VALUES (LAST_INSERT_ID());
SET @pMusica = LAST_INSERT_ID();

-- Sergio Álvarez Castro (Plástica)
INSERT INTO usuarios (nombre, apellidos, email, password, rol, activo)
VALUES ('Sergio', 'Álvarez Castro', 'sergio.alvarez@guardia.local', @hash, 'PROFESOR', TRUE);
INSERT INTO profesores (usuario_id) VALUES (LAST_INSERT_ID());
SET @pPlastica = LAST_INSERT_ID();

-- ---------------------------------------------------------------------
-- Horarios: (profesor, grupo, día 1=lunes..5=viernes, inicio, fin, materia)
-- ---------------------------------------------------------------------

-- Lunes
INSERT INTO horarios (profesor_id, grupo_id, dia_semana, hora_inicio, hora_fin, materia) VALUES
    (@pIngles, @g2A, 1, '09:00:00', '10:00:00', 'Inglés'),
    (@pNaturales, @g3A, 1, '09:00:00', '10:00:00', 'Ciencias Naturales'),
    (@pSociales, @g4A, 1, '09:00:00', '10:00:00', 'Ciencias Sociales'),
    (@pEF, @g5A, 1, '09:00:00', '10:00:00', 'Educación Física'),
    (@pMusica, @g6A, 1, '09:00:00', '10:00:00', 'Música'),
    (@pPlastica, @g1A, 1, '09:00:00', '10:00:00', 'Plástica'),
    (@pMates, @g3A, 1, '10:00:00', '11:00:00', 'Matemáticas'),
    (@pLengua, @g4A, 1, '10:00:00', '11:00:00', 'Lengua'),
    (@pSociales, @g5A, 1, '10:00:00', '11:00:00', 'Ciencias Sociales'),
    (@pEF, @g6A, 1, '10:00:00', '11:00:00', 'Educación Física'),
    (@pMusica, @g1A, 1, '10:00:00', '11:00:00', 'Música'),
    (@pPlastica, @g2A, 1, '10:00:00', '11:00:00', 'Plástica'),
    (@pMates, @g4A, 1, '11:30:00', '12:30:00', 'Matemáticas'),
    (@pLengua, @g5A, 1, '11:30:00', '12:30:00', 'Lengua'),
    (@pIngles, @g6A, 1, '11:30:00', '12:30:00', 'Inglés'),
    (@pNaturales, @g1A, 1, '11:30:00', '12:30:00', 'Ciencias Naturales'),
    (@pMusica, @g2A, 1, '11:30:00', '12:30:00', 'Música'),
    (@pPlastica, @g3A, 1, '11:30:00', '12:30:00', 'Plástica'),
    (@pMates, @g5A, 1, '12:30:00', '13:30:00', 'Matemáticas'),
    (@pLengua, @g6A, 1, '12:30:00', '13:30:00', 'Lengua'),
    (@pIngles, @g1A, 1, '12:30:00', '13:30:00', 'Inglés'),
    (@pNaturales, @g2A, 1, '12:30:00', '13:30:00', 'Ciencias Naturales'),
    (@pSociales, @g3A, 1, '12:30:00', '13:30:00', 'Ciencias Sociales'),
    (@pEF, @g4A, 1, '12:30:00', '13:30:00', 'Educación Física');

-- Martes
INSERT INTO horarios (profesor_id, grupo_id, dia_semana, hora_inicio, hora_fin, materia) VALUES
    (@pMates, @g3A, 2, '09:00:00', '10:00:00', 'Matemáticas'),
    (@pLengua, @g4A, 2, '09:00:00', '10:00:00', 'Lengua'),
    (@pSociales, @g5A, 2, '09:00:00', '10:00:00', 'Ciencias Sociales'),
    (@pEF, @g6A, 2, '09:00:00', '10:00:00', 'Educación Física'),
    (@pMusica, @g1A, 2, '09:00:00', '10:00:00', 'Música'),
    (@pPlastica, @g2A, 2, '09:00:00', '10:00:00', 'Plástica'),
    (@pMates, @g4A, 2, '10:00:00', '11:00:00', 'Matemáticas'),
    (@pLengua, @g5A, 2, '10:00:00', '11:00:00', 'Lengua'),
    (@pIngles, @g6A, 2, '10:00:00', '11:00:00', 'Inglés'),
    (@pNaturales, @g1A, 2, '10:00:00', '11:00:00', 'Ciencias Naturales'),
    (@pMusica, @g2A, 2, '10:00:00', '11:00:00', 'Música'),
    (@pPlastica, @g3A, 2, '10:00:00', '11:00:00', 'Plástica'),
    (@pMates, @g5A, 2, '11:30:00', '12:30:00', 'Matemáticas'),
    (@pLengua, @g6A, 2, '11:30:00', '12:30:00', 'Lengua'),
    (@pIngles, @g1A, 2, '11:30:00', '12:30:00', 'Inglés'),
    (@pNaturales, @g2A, 2, '11:30:00', '12:30:00', 'Ciencias Naturales'),
    (@pSociales, @g3A, 2, '11:30:00', '12:30:00', 'Ciencias Sociales'),
    (@pEF, @g4A, 2, '11:30:00', '12:30:00', 'Educación Física'),
    (@pIngles, @g6A, 2, '12:30:00', '13:30:00', 'Inglés'),
    (@pNaturales, @g1A, 2, '12:30:00', '13:30:00', 'Ciencias Naturales'),
    (@pSociales, @g2A, 2, '12:30:00', '13:30:00', 'Ciencias Sociales'),
    (@pEF, @g3A, 2, '12:30:00', '13:30:00', 'Educación Física'),
    (@pMusica, @g4A, 2, '12:30:00', '13:30:00', 'Música'),
    (@pPlastica, @g5A, 2, '12:30:00', '13:30:00', 'Plástica');

-- Miércoles
INSERT INTO horarios (profesor_id, grupo_id, dia_semana, hora_inicio, hora_fin, materia) VALUES
    (@pMates, @g4A, 3, '09:00:00', '10:00:00', 'Matemáticas'),
    (@pLengua, @g5A, 3, '09:00:00', '10:00:00', 'Lengua'),
    (@pIngles, @g6A, 3, '09:00:00', '10:00:00', 'Inglés'),
    (@pNaturales, @g1A, 3, '09:00:00', '10:00:00', 'Ciencias Naturales'),
    (@pMusica, @g2A, 3, '09:00:00', '10:00:00', 'Música'),
    (@pPlastica, @g3A, 3, '09:00:00', '10:00:00', 'Plástica'),
    (@pMates, @g5A, 3, '10:00:00', '11:00:00', 'Matemáticas'),
    (@pLengua, @g6A, 3, '10:00:00', '11:00:00', 'Lengua'),
    (@pIngles, @g1A, 3, '10:00:00', '11:00:00', 'Inglés'),
    (@pNaturales, @g2A, 3, '10:00:00', '11:00:00', 'Ciencias Naturales'),
    (@pSociales, @g3A, 3, '10:00:00', '11:00:00', 'Ciencias Sociales'),
    (@pEF, @g4A, 3, '10:00:00', '11:00:00', 'Educación Física'),
    (@pIngles, @g6A, 3, '11:30:00', '12:30:00', 'Inglés'),
    (@pNaturales, @g1A, 3, '11:30:00', '12:30:00', 'Ciencias Naturales'),
    (@pSociales, @g2A, 3, '11:30:00', '12:30:00', 'Ciencias Sociales'),
    (@pEF, @g3A, 3, '11:30:00', '12:30:00', 'Educación Física'),
    (@pMusica, @g4A, 3, '11:30:00', '12:30:00', 'Música'),
    (@pPlastica, @g5A, 3, '11:30:00', '12:30:00', 'Plástica'),
    (@pMates, @g1A, 3, '12:30:00', '13:30:00', 'Matemáticas'),
    (@pLengua, @g2A, 3, '12:30:00', '13:30:00', 'Lengua'),
    (@pSociales, @g3A, 3, '12:30:00', '13:30:00', 'Ciencias Sociales'),
    (@pEF, @g4A, 3, '12:30:00', '13:30:00', 'Educación Física'),
    (@pMusica, @g5A, 3, '12:30:00', '13:30:00', 'Música'),
    (@pPlastica, @g6A, 3, '12:30:00', '13:30:00', 'Plástica');

-- Jueves
INSERT INTO horarios (profesor_id, grupo_id, dia_semana, hora_inicio, hora_fin, materia) VALUES
    (@pMates, @g5A, 4, '09:00:00', '10:00:00', 'Matemáticas'),
    (@pLengua, @g6A, 4, '09:00:00', '10:00:00', 'Lengua'),
    (@pIngles, @g1A, 4, '09:00:00', '10:00:00', 'Inglés'),
    (@pNaturales, @g2A, 4, '09:00:00', '10:00:00', 'Ciencias Naturales'),
    (@pSociales, @g3A, 4, '09:00:00', '10:00:00', 'Ciencias Sociales'),
    (@pEF, @g4A, 4, '09:00:00', '10:00:00', 'Educación Física'),
    (@pIngles, @g6A, 4, '10:00:00', '11:00:00', 'Inglés'),
    (@pNaturales, @g1A, 4, '10:00:00', '11:00:00', 'Ciencias Naturales'),
    (@pSociales, @g2A, 4, '10:00:00', '11:00:00', 'Ciencias Sociales'),
    (@pEF, @g3A, 4, '10:00:00', '11:00:00', 'Educación Física'),
    (@pMusica, @g4A, 4, '10:00:00', '11:00:00', 'Música'),
    (@pPlastica, @g5A, 4, '10:00:00', '11:00:00', 'Plástica'),
    (@pMates, @g1A, 4, '11:30:00', '12:30:00', 'Matemáticas'),
    (@pLengua, @g2A, 4, '11:30:00', '12:30:00', 'Lengua'),
    (@pSociales, @g3A, 4, '11:30:00', '12:30:00', 'Ciencias Sociales'),
    (@pEF, @g4A, 4, '11:30:00', '12:30:00', 'Educación Física'),
    (@pMusica, @g5A, 4, '11:30:00', '12:30:00', 'Música'),
    (@pPlastica, @g6A, 4, '11:30:00', '12:30:00', 'Plástica'),
    (@pMates, @g2A, 4, '12:30:00', '13:30:00', 'Matemáticas'),
    (@pLengua, @g3A, 4, '12:30:00', '13:30:00', 'Lengua'),
    (@pIngles, @g4A, 4, '12:30:00', '13:30:00', 'Inglés'),
    (@pNaturales, @g5A, 4, '12:30:00', '13:30:00', 'Ciencias Naturales'),
    (@pMusica, @g6A, 4, '12:30:00', '13:30:00', 'Música'),
    (@pPlastica, @g1A, 4, '12:30:00', '13:30:00', 'Plástica');

-- Viernes
INSERT INTO horarios (profesor_id, grupo_id, dia_semana, hora_inicio, hora_fin, materia) VALUES
    (@pIngles, @g6A, 5, '09:00:00', '10:00:00', 'Inglés'),
    (@pNaturales, @g1A, 5, '09:00:00', '10:00:00', 'Ciencias Naturales'),
    (@pSociales, @g2A, 5, '09:00:00', '10:00:00', 'Ciencias Sociales'),
    (@pEF, @g3A, 5, '09:00:00', '10:00:00', 'Educación Física'),
    (@pMusica, @g4A, 5, '09:00:00', '10:00:00', 'Música'),
    (@pPlastica, @g5A, 5, '09:00:00', '10:00:00', 'Plástica'),
    (@pMates, @g1A, 5, '10:00:00', '11:00:00', 'Matemáticas'),
    (@pLengua, @g2A, 5, '10:00:00', '11:00:00', 'Lengua'),
    (@pSociales, @g3A, 5, '10:00:00', '11:00:00', 'Ciencias Sociales'),
    (@pEF, @g4A, 5, '10:00:00', '11:00:00', 'Educación Física'),
    (@pMusica, @g5A, 5, '10:00:00', '11:00:00', 'Música'),
    (@pPlastica, @g6A, 5, '10:00:00', '11:00:00', 'Plástica'),
    (@pMates, @g2A, 5, '11:30:00', '12:30:00', 'Matemáticas'),
    (@pLengua, @g3A, 5, '11:30:00', '12:30:00', 'Lengua'),
    (@pIngles, @g4A, 5, '11:30:00', '12:30:00', 'Inglés'),
    (@pNaturales, @g5A, 5, '11:30:00', '12:30:00', 'Ciencias Naturales'),
    (@pMusica, @g6A, 5, '11:30:00', '12:30:00', 'Música'),
    (@pPlastica, @g1A, 5, '11:30:00', '12:30:00', 'Plástica'),
    (@pMates, @g3A, 5, '12:30:00', '13:30:00', 'Matemáticas'),
    (@pLengua, @g4A, 5, '12:30:00', '13:30:00', 'Lengua'),
    (@pIngles, @g5A, 5, '12:30:00', '13:30:00', 'Inglés'),
    (@pNaturales, @g6A, 5, '12:30:00', '13:30:00', 'Ciencias Naturales'),
    (@pSociales, @g1A, 5, '12:30:00', '13:30:00', 'Ciencias Sociales'),
    (@pEF, @g2A, 5, '12:30:00', '13:30:00', 'Educación Física');

-- ---------------------------------------------------------------------
-- Disponibilidades para guardias: los 2 profesores libres de cada franja
-- ---------------------------------------------------------------------

-- Lunes
INSERT INTO disponibilidades (profesor_id, dia_semana, hora_inicio, hora_fin, tipo) VALUES
    (@pMates, 1, '09:00:00', '10:00:00', 'Guardia'),
    (@pLengua, 1, '09:00:00', '10:00:00', 'Guardia'),
    (@pIngles, 1, '10:00:00', '11:00:00', 'Guardia'),
    (@pNaturales, 1, '10:00:00', '11:00:00', 'Guardia'),
    (@pSociales, 1, '11:30:00', '12:30:00', 'Guardia'),
    (@pEF, 1, '11:30:00', '12:30:00', 'Guardia'),
    (@pMusica, 1, '12:30:00', '13:30:00', 'Guardia'),
    (@pPlastica, 1, '12:30:00', '13:30:00', 'Guardia');

-- Martes
INSERT INTO disponibilidades (profesor_id, dia_semana, hora_inicio, hora_fin, tipo) VALUES
    (@pIngles, 2, '09:00:00', '10:00:00', 'Guardia'),
    (@pNaturales, 2, '09:00:00', '10:00:00', 'Guardia'),
    (@pSociales, 2, '10:00:00', '11:00:00', 'Guardia'),
    (@pEF, 2, '10:00:00', '11:00:00', 'Guardia'),
    (@pMusica, 2, '11:30:00', '12:30:00', 'Guardia'),
    (@pPlastica, 2, '11:30:00', '12:30:00', 'Guardia'),
    (@pMates, 2, '12:30:00', '13:30:00', 'Guardia'),
    (@pLengua, 2, '12:30:00', '13:30:00', 'Guardia');

-- Miércoles
INSERT INTO disponibilidades (profesor_id, dia_semana, hora_inicio, hora_fin, tipo) VALUES
    (@pSociales, 3, '09:00:00', '10:00:00', 'Guardia'),
    (@pEF, 3, '09:00:00', '10:00:00', 'Guardia'),
    (@pMusica, 3, '10:00:00', '11:00:00', 'Guardia'),
    (@pPlastica, 3, '10:00:00', '11:00:00', 'Guardia'),
    (@pMates, 3, '11:30:00', '12:30:00', 'Guardia'),
    (@pLengua, 3, '11:30:00', '12:30:00', 'Guardia'),
    (@pIngles, 3, '12:30:00', '13:30:00', 'Guardia'),
    (@pNaturales, 3, '12:30:00', '13:30:00', 'Guardia');

-- Jueves
INSERT INTO disponibilidades (profesor_id, dia_semana, hora_inicio, hora_fin, tipo) VALUES
    (@pMusica, 4, '09:00:00', '10:00:00', 'Guardia'),
    (@pPlastica, 4, '09:00:00', '10:00:00', 'Guardia'),
    (@pMates, 4, '10:00:00', '11:00:00', 'Guardia'),
    (@pLengua, 4, '10:00:00', '11:00:00', 'Guardia'),
    (@pIngles, 4, '11:30:00', '12:30:00', 'Guardia'),
    (@pNaturales, 4, '11:30:00', '12:30:00', 'Guardia'),
    (@pSociales, 4, '12:30:00', '13:30:00', 'Guardia'),
    (@pEF, 4, '12:30:00', '13:30:00', 'Guardia');

-- Viernes
INSERT INTO disponibilidades (profesor_id, dia_semana, hora_inicio, hora_fin, tipo) VALUES
    (@pMates, 5, '09:00:00', '10:00:00', 'Guardia'),
    (@pLengua, 5, '09:00:00', '10:00:00', 'Guardia'),
    (@pIngles, 5, '10:00:00', '11:00:00', 'Guardia'),
    (@pNaturales, 5, '10:00:00', '11:00:00', 'Guardia'),
    (@pSociales, 5, '11:30:00', '12:30:00', 'Guardia'),
    (@pEF, 5, '11:30:00', '12:30:00', 'Guardia'),
    (@pMusica, 5, '12:30:00', '13:30:00', 'Guardia'),
    (@pPlastica, 5, '12:30:00', '13:30:00', 'Guardia');

-- ---------------------------------------------------------------------
-- Ausencias. @lunes = el lunes de la semana que viene.
-- WEEKDAY() devuelve 0 para el lunes y 6 para el domingo.
-- ---------------------------------------------------------------------
SET @lunes = CURDATE() + INTERVAL (7 - WEEKDAY(CURDATE())) DAY;

-- 1) ACEPTADA: Ana (Matemáticas), martes, día completo.
--    Ana da 3 clases ese día, así que tiene 3 coberturas:
--    la primera ya está cubierta por Laura y las otras dos están pendientes.
INSERT INTO ausencias (profesor_id, fecha, hora_inicio, hora_fin, observaciones, estado)
VALUES (@pMates, @lunes + INTERVAL 1 DAY, '09:00:00', '13:30:00', 'Curso de formación', 'ACEPTADA');
SET @ausAna = LAST_INSERT_ID();

-- 09:00-10:00, grupo 3A (candidatos: Laura y David)
INSERT INTO coberturas (ausencia_id, grupo_id, hora_inicio, hora_fin, materia, estado)
VALUES (@ausAna, @g3A, '09:00:00', '10:00:00', 'Matemáticas', 'CUBIERTA');
INSERT INTO guardias (cobertura_id, profesor_id, estado)
VALUES (LAST_INSERT_ID(), @pIngles, 'ASIGNADA');

-- 10:00-11:00, grupo 4A (candidatos: Marta y Pablo)
INSERT INTO coberturas (ausencia_id, grupo_id, hora_inicio, hora_fin, materia, estado)
VALUES (@ausAna, @g4A, '10:00:00', '11:00:00', 'Matemáticas', 'PENDIENTE');

-- 11:30-12:30, grupo 5A (candidatos: Elena y Sergio)
INSERT INTO coberturas (ausencia_id, grupo_id, hora_inicio, hora_fin, materia, estado)
VALUES (@ausAna, @g5A, '11:30:00', '12:30:00', 'Matemáticas', 'PENDIENTE');

-- 2) PENDIENTE: Javier (Lengua), jueves de 11:30 a 12:30 (tiene clase a esa hora).
--    Sin coberturas: el backend las genera cuando jefatura la acepta.
INSERT INTO ausencias (profesor_id, fecha, hora_inicio, hora_fin, observaciones, estado)
VALUES (@pLengua, @lunes + INTERVAL 3 DAY, '11:30:00', '12:30:00', 'Cita médica', 'PENDIENTE');
