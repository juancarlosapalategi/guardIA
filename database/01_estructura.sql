CREATE DATABASE IF NOT EXISTS guardia_java
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE guardia_java;

CREATE TABLE usuarios (
                          id BIGINT AUTO_INCREMENT PRIMARY KEY,
                          nombre VARCHAR(100) NOT NULL,
                          apellidos VARCHAR(100) NOT NULL,
                          email VARCHAR(150) NOT NULL UNIQUE,
                          password VARCHAR(255) NOT NULL,
                          rol VARCHAR(20) NOT NULL,
                          activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE profesores (
                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                            usuario_id BIGINT NOT NULL UNIQUE,
                            FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

CREATE TABLE grupos (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        nombre VARCHAR(50) NOT NULL UNIQUE,
                        etapa VARCHAR(50) NOT NULL,
                        activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE horarios (
                          id BIGINT AUTO_INCREMENT PRIMARY KEY,
                          profesor_id BIGINT NOT NULL,
                          grupo_id BIGINT NOT NULL,
                          dia_semana INT NOT NULL,
                          hora_inicio TIME NOT NULL,
                          hora_fin TIME NOT NULL,
                          materia VARCHAR(100) NOT NULL,
                          FOREIGN KEY (profesor_id) REFERENCES profesores(id),
                          FOREIGN KEY (grupo_id) REFERENCES grupos(id),
                          CHECK (dia_semana BETWEEN 1 AND 5),
                          CHECK (hora_inicio < hora_fin)
);

CREATE TABLE disponibilidades (
                                  id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                  profesor_id BIGINT NOT NULL,
                                  dia_semana INT NOT NULL,
                                  hora_inicio TIME NOT NULL,
                                  hora_fin TIME NOT NULL,
                                  tipo VARCHAR(50) NOT NULL,
                                  FOREIGN KEY (profesor_id) REFERENCES profesores(id),
                                  CHECK (dia_semana BETWEEN 1 AND 5),
                                  CHECK (hora_inicio < hora_fin)
);

CREATE TABLE ausencias (
                           id BIGINT AUTO_INCREMENT PRIMARY KEY,
                           profesor_id BIGINT NOT NULL,
                           fecha DATE NOT NULL,
                           hora_inicio TIME NOT NULL,
                           hora_fin TIME NOT NULL,
                           observaciones VARCHAR(500),
                           estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
                           FOREIGN KEY (profesor_id) REFERENCES profesores(id),
                           CHECK (hora_inicio < hora_fin)
);

CREATE TABLE coberturas (
                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                            ausencia_id BIGINT NOT NULL,
                            grupo_id BIGINT NOT NULL,
                            hora_inicio TIME NOT NULL,
                            hora_fin TIME NOT NULL,
                            materia VARCHAR(100) NOT NULL,
                            estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
                            FOREIGN KEY (ausencia_id) REFERENCES ausencias(id),
                            FOREIGN KEY (grupo_id) REFERENCES grupos(id),
                            CHECK (hora_inicio < hora_fin)
);

CREATE TABLE guardias (
                          id BIGINT AUTO_INCREMENT PRIMARY KEY,
                          cobertura_id BIGINT NOT NULL,
                          profesor_id BIGINT NOT NULL,
                          estado VARCHAR(20) NOT NULL DEFAULT 'ASIGNADA',
                          FOREIGN KEY (cobertura_id) REFERENCES coberturas(id),
                          FOREIGN KEY (profesor_id) REFERENCES profesores(id)
);