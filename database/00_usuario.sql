-- Usuario de la aplicación para DESARROLLO. La contraseña está documentada en el README:
-- no usar en producción.
CREATE USER IF NOT EXISTS 'guardia_java_user'@'%' IDENTIFIED BY 'guardia_dev';
GRANT ALL PRIVILEGES ON guardia_java.* TO 'guardia_java_user'@'%';
FLUSH PRIVILEGES;
