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

Con MariaDB arrancado, ejecutar en orden los scripts de `database/`. Crean la base `guardia_java`. El usuario `guardia_java_user` debe existir y tener permisos sobre ella.

### 2. Backend

Requiere JDK 17 o superior.

```bash
export GUARDIA_DB_PASSWORD=...      # contraseña de guardia_java_user
export GUARDIA_ADMIN_PASSWORD=...   # solo la primera vez: crea admin@guardia.local
cd backend
./mvnw spring-boot:run
```

API en http://localhost:8080/api. Usuario inicial de jefatura: `admin@guardia.local`.

### 3. App Android

Pendiente (fases A0–A6 de la [hoja de ruta](docs/arquitectura.md#7-hoja-de-ruta)).
