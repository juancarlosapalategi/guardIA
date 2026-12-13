# guardIA

Aplicación para la gestión de guardias docentes. Proyecto final del ciclo de Desarrollo de Aplicaciones Multiplataforma (UNIR FP, 2026/2027).

Autores: Aitor Serrano De la Fuente, Juan Carlos Apalategui Menéndez, Sofía Fernández Feijoo.

| Carpeta | Contenido |
|---|---|
| [`database/`](database/) | Scripts de MariaDB/MySQL |
| [`backend/`](backend/) | Spring Boot: API REST que usa la app |
| `android/` | App Android (Kotlin + Jetpack Compose). Pendiente de crear |
| [`docs/`](docs/) | [Arquitectura y contrato de la API](docs/arquitectura.md) · [Plan](docs/plan-backend.md) y [tareas](docs/tasks-backend.md) del backend |

## Puesta en marcha

### 1. Base de datos

Los scripts de [`database/`](database/) crean la base `guardia_java`, el usuario `guardia_java_user` (contraseña de desarrollo: `guardia_dev`) y datos de prueba.

**Con Docker** (recomendado; no hace falta instalar MariaDB), desde la raíz del repositorio:

```bash
docker compose up -d --wait   # levanta MariaDB y espera a que esté lista
docker compose down           # la para; los datos se conservan
docker compose down -v        # la para y BORRA los datos
```

- Los scripts solo se ejecutan la primera vez. Si cambian, o para recuperar los datos de prueba iniciales: `docker compose down -v` y volver a levantar.
- Usa el puerto 3306: antes hay que parar cualquier MariaDB o MySQL instalado en el equipo.

**Sin Docker:** con MariaDB arrancado, ejecutar como administrador los scripts `00` a `03` de `database/`, en orden.

### 2. Backend

Requiere JDK 17 o superior.

En Linux, macOS o Git Bash:

```bash
export GUARDIA_DB_PASSWORD=guardia_dev
export GUARDIA_ADMIN_PASSWORD=...   # solo la primera vez: crea admin@guardia.local
cd backend
./mvnw spring-boot:run
```

En PowerShell:

```powershell
$env:GUARDIA_DB_PASSWORD = "guardia_dev"
$env:GUARDIA_ADMIN_PASSWORD = "..."   # solo la primera vez: crea admin@guardia.local
cd backend
.\mvnw.cmd spring-boot:run
```

API en http://localhost:8080/api. Usuario inicial de jefatura: `admin@guardia.local`. Si se borran los datos de la base, hay que volver a indicar `GUARDIA_ADMIN_PASSWORD`.

### 3. App Android

Pendiente (fases A0–A6 de la [hoja de ruta](docs/arquitectura.md#7-hoja-de-ruta)).
