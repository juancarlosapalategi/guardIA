# guardIA

Aplicación para la gestión de guardias docentes. Proyecto final del ciclo de Desarrollo de Aplicaciones Multiplataforma (UNIR FP, 2026/2027).

Autores: Aitor Serrano De la Fuente, Juan Carlos Apalategui Menéndez, Sofía Fernández Feijoo.

| Carpeta | Contenido |
|---|---|
| [`database/`](database/) | Scripts de MariaDB/MySQL |
| [`backend/`](backend/) | Spring Boot: API REST que usa la app |
| [`android/`](android/) | App Android nativa (Kotlin + Jetpack Compose) |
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

API en http://localhost:8080/api.

### Usuarios de prueba

| Rol | Email | Contraseña |
|---|---|---|
| Jefatura (`ADMIN`) | `admin@guardia.local` | La indicada en `GUARDIA_ADMIN_PASSWORD` la primera vez |
| Profesorado (`PROFESOR`) | `ana.garcia@guardia.local`<br>`javier.martin@guardia.local`<br>`laura.sanchez@guardia.local`<br>`david.fernandez@guardia.local`<br>`marta.romero@guardia.local`<br>`pablo.navarro@guardia.local`<br>`elena.jimenez@guardia.local`<br>`sergio.alvarez@guardia.local` | `profesor123` |

El administrador lo crea el backend al arrancar; el profesorado viene de [`database/03_datos_prueba.sql`](database/03_datos_prueba.sql). Si se borran los datos de la base, hay que volver a indicar `GUARDIA_ADMIN_PASSWORD`.

### Probar la API

Con el backend arrancado (en PowerShell, `curl.exe` en lugar de `curl`):

```bash
curl -u ana.garcia@guardia.local:profesor123 http://localhost:8080/api/auth/yo
```

Debe devolver los datos de la profesora, con `"rol":"PROFESOR"` y su `profesorId`.

También hay una colección de Postman en [`docs/postman/`](docs/postman/): importarla y, en la pestaña *Variables* de la colección, escribir la contraseña del administrador en `adminPassword`.

### 3. App Android

Requiere Android Studio y el SDK de Android (API 36). Abre la carpeta [`android/`](android/) en Android Studio o compílala desde PowerShell:

```powershell
cd android
.\gradlew.bat assembleDebug
```

Para ejecutarla en un emulador, créalo desde Device Manager en Android Studio, inicia el backend y pulsa **Run**. El login consulta `GET /api/auth/yo` con HTTP Basic; la app usa `http://10.0.2.2:8080/api/` desde el emulador. Tras autenticarse muestra los datos del usuario y su rol. Las pantallas principales siguen pendientes según las fases A0–A6 de la [hoja de ruta](docs/arquitectura.md#7-hoja-de-ruta).

Para conectarla con el backend en desarrollo:

- Desde el emulador: `http://10.0.2.2:8080/api/`.
- Desde un móvil en la misma red: `http://<IP del PC>:8080/api/` (puede hacer falta abrir el puerto 8080 en el firewall).
- Es HTTP sin cifrar, que Android bloquea por defecto: hay que permitirlo en `network_security_config.xml` ([estructura de la app](docs/arquitectura.md#52-estructura-de-carpetas)).
- Los endpoints y sus respuestas están en el [contrato de la API](docs/arquitectura.md#44-contrato-de-la-api-v1).
