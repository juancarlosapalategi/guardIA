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

### Todo con Docker (para usar la API desde la app o en una demo)

Solo hace falta [Docker Desktop](https://www.docker.com/products/docker-desktop/): no hay que instalar Java, Maven ni MariaDB. Desde la raíz del repositorio:

```bash
docker compose up -d --wait           # levanta la base de datos y el backend, y espera a que estén listos
docker compose up -d --wait --build   # lo mismo, pero reconstruyendo el backend (tras un git pull que lo cambie)
docker compose logs -f backend        # ver el log del backend
docker compose down                   # lo para; los datos se conservan
docker compose down -v                # lo para y BORRA los datos
```

- La primera vez tarda un par de minutos: descarga las imágenes y compila el backend dentro de Docker. Después arranca en unos segundos.
- API en http://localhost:8080/api. El administrador es `admin@guardia.local` con contraseña `admin123` ([usuarios de prueba](#usuarios-de-prueba)).
- Usa los puertos 3306 y 8080: antes hay que parar cualquier MariaDB o MySQL instalado en el equipo y el backend si está arrancado con `mvnw` o desde el IDE.
- Al actualizar el código, `docker compose up` sin `--build` sigue usando el backend que se compiló la última vez.

Para **desarrollar el backend** conviene arrancarlo con `mvnw` o desde el IDE: pasos 1 y 2.

### 1. Base de datos

Los scripts de [`database/`](database/) crean la base `guardia_java`, el usuario `guardia_java_user` (contraseña de desarrollo: `guardia_dev`) y datos de prueba.

**Con Docker** (recomendado; no hace falta instalar MariaDB), desde la raíz del repositorio:

```bash
docker compose up -d --wait db   # levanta solo MariaDB y espera a que esté lista
docker compose down              # la para; los datos se conservan
docker compose down -v           # la para y BORRA los datos
```

- Hay que indicar `db`: sin él se levanta también el backend en Docker y ocupa el puerto 8080.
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
| Jefatura (`ADMIN`) | `admin@guardia.local` | `admin123` con el backend en Docker; con `mvnw`, la indicada en `GUARDIA_ADMIN_PASSWORD` la primera vez |
| Profesorado (`PROFESOR`) | `ana.garcia@guardia.local`<br>`javier.martin@guardia.local`<br>`laura.sanchez@guardia.local`<br>`david.fernandez@guardia.local`<br>`marta.romero@guardia.local`<br>`pablo.navarro@guardia.local`<br>`elena.jimenez@guardia.local`<br>`sergio.alvarez@guardia.local` | `profesor123` |

El administrador lo crea el backend la primera vez que arranca con la base vacía; el profesorado viene de [`database/03_datos_prueba.sql`](database/03_datos_prueba.sql). La contraseña del administrador se fija entonces y no cambia aunque después se arranque de la otra forma: si la base se creó con `mvnw`, el administrador conserva esa contraseña también en Docker. Para empezar de cero, `docker compose down -v` (borra los datos). Con `mvnw`, si se borran los datos de la base, hay que volver a indicar `GUARDIA_ADMIN_PASSWORD`.

### Probar la API

Con el backend arrancado (en PowerShell, `curl.exe` en lugar de `curl`):

```bash
curl -u ana.garcia@guardia.local:profesor123 http://localhost:8080/api/auth/yo
```

Debe devolver los datos de la profesora, con `"rol":"PROFESOR"` y su `profesorId`.

También hay una colección de Postman en [`docs/postman/`](docs/postman/): importarla y, en la pestaña *Variables* de la colección, escribir la contraseña del administrador en `adminPassword` (`admin123` con el backend en Docker).

### 3. App Android

Pendiente (fases A0–A6 de la [hoja de ruta](docs/arquitectura.md#7-hoja-de-ruta)). Para conectarla con el backend en desarrollo:

- Desde el emulador: `http://10.0.2.2:8080/api/`.
- Desde un móvil en la misma red: `http://<IP del PC>:8080/api/` (puede hacer falta abrir el puerto 8080 en el firewall).
- Es HTTP sin cifrar, que Android bloquea por defecto: hay que permitirlo en `network_security_config.xml` ([estructura de la app](docs/arquitectura.md#52-estructura-de-carpetas)).
- Los endpoints y sus respuestas están en el [contrato de la API](docs/arquitectura.md#44-contrato-de-la-api-v1).
