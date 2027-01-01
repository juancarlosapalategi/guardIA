# Plan del backend

Cómo se va a construir el backend de guardIA, fase a fase. Responsables: Aitor y Juan Carlos. La app Android la desarrolla Sofía Fernández **en paralelo**, consumiendo esta API.

- Visión general, decisiones y **contrato de la API**: [arquitectura.md](arquitectura.md) (sección 4).
- Lista de tareas para ir marcando: [tasks-backend.md](tasks-backend.md).
- Este documento explica el **cómo** y el **porqué** de cada fase. Si una tarea no está clara, aquí está el criterio.

---

## 1. Objetivo del backend

Convertir el backend actual (Spring Boot con panel web Thymeleaf) en una **API REST pura** que cubra todo lo que necesita la app:

- Zona profesor: horario, guardias, ausencias.
- Zona jefatura: ausencias, coberturas y guardias del día, y datos del centro (profesores, grupos, horarios, disponibilidades).

La lógica de negocio ya existe y funciona (`service/`). El trabajo principal es **exponerla bien por HTTP**: DTO, seguridad, errores, pruebas y datos para probar.

## 2. Principios

1. **Desbloquear al compañero de Android cuanto antes.** El orden de las fases sigue el orden en que la app necesita los endpoints: login, luego la zona profesor y después la de jefatura.
2. **El contrato manda.** Lo que se implementa coincide con [arquitectura.md §4.4](arquitectura.md#44-contrato-de-la-api-v1). Si hay que cambiar una ruta, un campo o un código de respuesta, se cambia también la tabla en el mismo commit y se avisa al compañero de Android.
3. **No tocar la lógica que funciona** si no hace falta. Los servicios se amplían; no se reescriben.
4. **Cada fase termina con algo comprobable**, probado en Postman y anotado en `tasks-backend.md`.
5. **Sencillo y explicable** antes que "profesional": nada de MapStruct, Lombok, capas extra ni patrones que no se vayan a contar en la memoria.

## 3. Fases

Resumen:

| Fase | Nombre | Entrega al compañero de Android |
|---|---|---|
| B0 | Puesta en orden | Documentación y contrato de la API |
| B1 | Base de la API | Backend arrancable con datos de prueba y `GET /api/auth/yo` → **puede hacer el login** |
| B2 | API zona profesor | Endpoints `/api/profesor/**` → **puede hacer la zona profesor** |
| B3 | API jefatura: día a día | Ausencias, coberturas y guardias → **puede hacer Ausencias y Guardias de jefatura** |
| B4 | API jefatura: datos del centro | CRUD de profesores, grupos, horarios, disponibilidades → **puede hacer la pestaña Centro** |
| B5 | Calidad | Tests, errores revisados, colección Postman completa |
| B6 | Opcionales | Según tiempo: orden de candidatos, asignación automática, estadísticas, JWT, push, despliegue |
| B7 | Cierre | Material del backend para la memoria |

### B0. Puesta en orden (hecha)

Rama `aitor-dev`, renombrado Zaintzak → guardIA, documentación inicial.

### B1. Base de la API

La fase más importante: deja montado todo lo que las demás fases reutilizan. Orden recomendado:

**1. Guardar el panel web antes de quitarlo.** Etiqueta git `panel-web-thymeleaf` sobre el commit `8810cef` (el último con la web, ya con los paquetes renombrados a guardIA; `d93efd4` también la tiene, pero con los nombres antiguos). Así el código se puede consultar siempre con `git checkout panel-web-thymeleaf`.

**2. Base de datos para desarrollo.**
- `database/00_usuario.sql`: `CREATE USER IF NOT EXISTS 'guardia_java_user'@'%' IDENTIFIED BY '...'` + `GRANT ALL PRIVILEGES ON guardia_java.*`. La contraseña es solo de desarrollo y se documenta en el README.
- `database/03_datos_prueba.sql`: un centro pequeño pero suficiente para probar el flujo entero:
  - 6–8 profesores (usuario + profesor), todos con la misma contraseña de prueba (hash BCrypt generado una vez; la contraseña en claro, en un comentario del script).
  - Horarios de lunes a viernes para los grupos que ya existen.
  - Disponibilidades que dejen al menos 2–3 candidatos en cada franja.
  - Alguna ausencia `PENDIENTE` y otra `ACEPTADA` con sus coberturas, para que las pantallas no salgan vacías.
- `docker-compose.yml` en la raíz (recomendado): un servicio MariaDB que monta `database/` en `/docker-entrypoint-initdb.d`, de modo que al arrancar la primera vez ejecuta los scripts en orden. Con esto el compañero de Android levanta la BD con un comando, sin instalar MariaDB. El backend se sigue arrancando con `mvnw`.

**3. Rescatar la lógica que vive en los controladores web.** `GuardiaController.editar` calcula los candidatos para *cambiar* una guardia (excluye la propia guardia al comprobar solapes). Pasa a `GuardiaService.buscarCandidatos(Long coberturaId, Long guardiaActualId)`. Revisar el resto de controladores web por si hay más casos (validaciones de "profesor activo" en `AusenciaController.guardarAdmin`, por ejemplo) y llevarlos al servicio correspondiente.

**4. Retirar Thymeleaf.**
- Borrar `controller/*` actuales, `resources/templates/`, `resources/static/`.
- Quitar del `pom.xml`: `spring-boot-starter-thymeleaf`, `thymeleaf-extras-springsecurity6`, `spring-boot-starter-thymeleaf-test`.
- Quitar `spring.thymeleaf.cache` de `application.properties`.
- Debe compilar (`./mvnw -DskipTests package`).

**5. Seguridad.** Reescribir `SecurityConfig` con una sola cadena: HTTP Basic, sin sesión, CSRF desactivado, `/api/admin/**` → `ADMIN`, `/api/profesor/**` → `PROFESOR`, resto de `/api/**` autenticado, todo lo demás `denyAll`. El código de referencia está en [arquitectura.md §4.3](arquitectura.md#43-seguridad). `UsuarioDetailsService` no cambia.

**6. Errores.** Crear:
- `exception/NoEncontradoException` (extiende `RuntimeException`): para "no existe el recurso".
- `controller/ApiErrores` (`@RestControllerAdvice`), que traduce a JSON `{"mensaje": "..."}`:
  - `IllegalArgumentException` → 400 (las que ya lanzan los servicios).
  - `NoEncontradoException` → 404.
  - `MethodArgumentNotValidException` (falla `@Valid`) → 400 con el primer mensaje de validación.
  - `HttpMessageNotReadableException` (JSON mal formado, fecha con formato incorrecto) → 400 "Datos con formato incorrecto".
  - 401 y 403 los gestiona Spring Security; no hace falta tocarlos (en B5.7 se les da también el formato `{"mensaje"}`).

**7. Primer endpoint.** `UsuarioDTO` (record) y `AuthController` con `GET /api/auth/yo`. Devuelve los datos del usuario autenticado y su `profesorId` (`null` para el admin, que no tiene fila en `profesores`). Es lo que usa la app para hacer el login y saber qué zona abrir.

**8. Tests sin base de datos.** El test actual `contextLoads` arranca toda la aplicación y necesita MariaDB, así que `./mvnw test` falla en cualquier equipo sin BD. Se elimina y se sustituye por tests que no la necesitan (ver B5). En B1 basta con un primer test unitario con Mockito para dejar la estructura hecha (por ejemplo, `HorarioService.coincidenHoras`).

**9. Postman.** Colección `docs/postman/guardIA.postman_collection.json` con una variable `baseUrl` y autenticación Basic configurada a nivel de colección. En B1 tiene solo `GET /api/auth/yo` (admin y profesor de prueba); crece en cada fase.

**Hecho cuando:** con la BD levantada y el backend arrancado, `GET /api/auth/yo` responde 200 con el usuario correcto, 401 sin credenciales, y `./mvnw test` pasa sin BD.

### B2. API zona profesor

**DTO de salida** (records en `dto/`, cada uno con `static X desde(Entidad e)`): `ProfesorDTO`, `GrupoDTO`, `HorarioDTO`, `AusenciaDTO`, `CoberturaDTO`, `GuardiaDTO`. Se crean aquí porque se reutilizan en B3 y B4.

**DTO de entrada:** `NuevaAusenciaDTO {fecha, horaInicio, horaFin, observaciones}` con anotaciones de validación (`@NotNull` en fecha y horas, `@Size(max = 500)` en observaciones) y `@Valid` en el controlador.

**Controlador:** `ZonaProfesorController` con `@RequestMapping("/api/profesor")`. Obtiene el profesor autenticado con `Principal.getName()` (el email) → `profesorService.buscarPorEmail(...)`. Conviene un método privado `profesorActual(Principal)` que lance `NoEncontradoException` si no existe.

**Cambio en servicio:** `GuardiaService` necesita un método que devuelva solo las guardias `ASIGNADA` de un profesor (`listarPorProfesor` devolvía también las canceladas). Hecho en B2.2: `listarAsignadasPorProfesor`, con `findByProfesorIdAndEstado` ampliado para ordenar por fecha (la más reciente primero) y hora.

**Hecho cuando:** en Postman, un profesor de prueba ve su horario, sus guardias y sus ausencias, y crea una ausencia que aparece en `GET /api/profesor/ausencias` con estado `PENDIENTE`. Un admin recibe 403 en estas rutas.

### B3. API jefatura: día a día

**Controladores:**
- `AusenciaController` (`/api/admin/ausencias`): listar con filtro opcional `?estado=`, registrar para un profesor (`NuevaAusenciaAdminDTO` con `profesorId`), aceptar, rechazar.
- `GuardiaController` (`/api/admin/guardias` y `/api/admin/coberturas`): guardias del día (`GuardiasDelDiaDTO {coberturasPendientes, guardias}`), candidatos de una cobertura, candidatos para cambiar una guardia, asignar, cambiar profesor, cancelar.

**Cambios en servicios:**
- `AusenciaService.listarPorEstado(String)` si hace falta.
- Los métodos `aceptar`, `rechazar`, `asignar`, `modificar` y `cancelar` ya existen y lanzan `IllegalArgumentException` con mensajes en español: los mensajes llegan tal cual a la app.
- Donde hoy se devuelve `null` por "no encontrado", el controlador lanza `NoEncontradoException` → 404.

**Hecho cuando:** en Postman se completa el flujo: profesor crea ausencia → admin la acepta → `GET /api/admin/guardias?fecha=...` muestra las coberturas → candidatos → asignar → el profesor sustituto la ve en `GET /api/profesor/guardias` → cancelar → la cobertura vuelve a pendientes.

### B4. API jefatura: datos del centro

Cuatro controladores con el mismo esquema: `ProfesorController`, `GrupoController`, `HorarioController`, `DisponibilidadController`, todos bajo `/api/admin/`. Se empieza por **grupos** (el más simple) y los demás se copian de él.

- DTO de entrada con validación: `ProfesorFormDTO` (`@NotBlank`, `@Email`; `password` obligatoria al crear y opcional al editar, comprobado en el servicio), `GrupoFormDTO`, `HorarioFormDTO`, `DisponibilidadFormDTO` (`diaSemana` con `@Min(1) @Max(5)`).
- `ProfesorDTO` incluye `email` y `activo` (nunca la contraseña).
- `DELETE` de horarios y disponibilidades: comprobar que existe antes de borrar (404 si no). Hoy los servicios hacen `deleteById` sin comprobar.
- Los servicios ya validan solapes de horarios y disponibilidades: no hace falta lógica nueva, solo exponerla.

**Hecho cuando:** partiendo de la BD sin datos de prueba, se puede crear por Postman un grupo, un profesor, su horario y sus disponibilidades, y después el flujo de B3 funciona con ellos.

### B5. Calidad

- **Tests unitarios (JUnit 5 + Mockito)** de las reglas importantes, sin BD:
  - `CoberturaService.generarCoberturas`: ausencia de día completo; ausencia parcial que corta una clase (la cobertura se recorta al tramo); ausencia sin clases.
  - `GuardiaService.puedeRealizarGuardia`: sin disponibilidad, con clase, ausente, con otra guardia, el propio ausente, caso válido.
  - `AusenciaService.registrar`: fin de semana, horas al revés, solape con otra ausencia.
- **Un test de controlador con `@WebMvcTest`** que compruebe la seguridad: 401 sin credenciales, 403 con rol equivocado, 200 con el correcto. En Spring Boot 4 los mocks se declaran con `@MockitoBean` (no `@MockBean`).
- Revisar pendientes de [arquitectura.md §8](arquitectura.md#8-pendientes-y-observaciones-del-código-actual): decidir si se permiten ausencias en fechas pasadas; cambiar `System.out.println` de `DatosIniciales` por un logger.
- Errores que llegan a la app (B5.7): todos con `{"mensaje": "..."}`, también los que no pasan por `ApiErrores` (401 y 403, con un *entry point* y un `accessDeniedHandler` en `SecurityConfig`) y los de Spring MVC (404 de ruta, 405, 415) y el 500. Las peticiones simultáneas que chocan en la BD dan 409, y asignar bloquea la cobertura (`SELECT ... FOR UPDATE`) para que la segunda asignación reciba el 400 de la regla. Igual aceptar y rechazar bloquean la ausencia, y cambiar y cancelar la guardia (B5.9): así no dependen de `innodb_snapshot_isolation`, que solo viene activado en MariaDB 11.6 o posterior (el `docker-compose.yml` fija la 11.8). Tabla en [arquitectura.md §4.4](arquitectura.md#44-contrato-de-la-api-v1).
- Datos de entrada (B5.5 y B5.7): ausencias desde hace 30 días hasta dentro de un año; horas sin segundos; espacios de los extremos (también los duros) quitados en el constructor de los DTO antes de validar; ids y `diaSemana` solo como enteros JSON.
- Colección Postman completa, ordenada por carpetas (Auth, Profesor, Jefatura día a día, Centro) y con el flujo de B3 ejecutable de principio a fin.

### B6. Opcionales (elegir según tiempo, en este orden)

| | Qué | Cómo | Toca la BD |
|---|---|---|---|
| a | Ordenar candidatos | Contar las guardias `ASIGNADA` de cada candidato (una sola consulta agrupada, `GuardiaRepository.contarAsignadasPorProfesor`, la misma de (c)), barajar la lista (`Collections.shuffle`) y ordenarla de menos a más guardias. Al barajar antes de ordenar, los empates quedan al azar. El `Random` se puede cambiar en los tests. Hecho | No |
| b | Asignación automática | Solo si se pide: `POST /aceptar?asignar=true` (sin el parámetro, todo sigue igual). `GuardiaService.asignarAutomaticamente` recibe las coberturas que quedan sin cubrir (las que devuelve `generarCoberturas` y las que libera `cancelarPorAusencia`), las recorre por hora de inicio y llama a `asignar` con el primer candidato de (a); los candidatos se recalculan en cada una, para que no le caigan todas al mismo. Si no hay candidatos, la cobertura queda pendiente. Todo en la transacción de `aceptar`; responde `204`. Jefatura puede cambiarla igual que ahora. Hecho | No |
| c | Estadísticas | `GET /api/admin/estadisticas/guardias?desde=&hasta=` → `[{profesor, guardias}]`. La consulta cuenta en una subconsulta por profesor (con un `LEFT JOIN` y el filtro de fechas en el `WHERE` desaparecerían los que tienen 0). Salen todos los profesores, de más a menos guardias y a igual número por apellidos y nombre; `desde` posterior a `hasta` → 400. Hecho | No |
| d | JWT | `POST /api/auth/login` devuelve un token; filtro que lo valida. Sustituye a Basic | No |
| e | Notificaciones push | Tabla nueva `dispositivos (profesor_id, token_fcm)`, endpoint para registrar el token, envío con Firebase Admin SDK al asignar una guardia. Requiere coordinar con la app | Sí |
| f | Despliegue | `Dockerfile` del backend en dos etapas (compilar con Maven sobre el JDK; ejecutar el `.jar` sobre el JRE) y servicio `backend` en el `docker-compose.yml`, que arranca cuando la BD está lista y se conecta a ella por el nombre del servicio (`SPRING_DATASOURCE_URL`, sin tocar `application.properties`). Solo para desarrollo y demo: contraseñas a la vista, sin HTTPS ni servidor en internet. Hecho | No |

(a), (b) y (c) son los que más acercan el proyecto a lo que prometía la memoria.

### B7. Cierre

Material del backend para la memoria: diagrama entidad-relación, tabla de endpoints (sale de arquitectura.md §4.4), explicación de la seguridad elegida y sus límites, capturas de Postman, resultado de los tests y decisiones tomadas (registro de [tasks-backend.md](tasks-backend.md)).

---

## 4. Coordinación con la app

- El contrato es [arquitectura.md §4.4](arquitectura.md#44-contrato-de-la-api-v1). La app puede empezar a programar contra él antes de que exista el endpoint.
- Al terminar cada fase B1–B4, avisar al compañero de Android de qué endpoints están listos (la tabla de la sección 3 dice qué desbloquea cada una).
- Usuarios de prueba y contraseña: en el README y en el comentario de `03_datos_prueba.sql`.
- Para probar desde el móvil físico, el backend debe ser accesible por la IP del PC (Spring escucha en todas las interfaces por defecto; puede hacer falta abrir el puerto 8080 en el firewall de Windows).
- No hace falta configurar CORS: una app Android nativa no lo usa.

## 5. Notas técnicas

- **Spring Boot 4.2 / Spring Framework 7.** Diferencias que pueden aparecer al copiar ejemplos de internet escritos para Boot 3:
  - Jackson 3: los paquetes son `tools.jackson.*` en vez de `com.fasterxml.jackson.*` (salvo las anotaciones, que siguen en `com.fasterxml.jackson.annotation`).
  - En tests, `@MockitoBean` sustituye a `@MockBean`.
  - Los starters de web se llaman `spring-boot-starter-webmvc` y sus módulos de test van por separado (ya están en el `pom.xml`).
- **Java 17**: los DTO son `record`; los `switch` con flechas y `var` están permitidos.
- **`open-in-view=false`**: los DTO se construyen con las entidades ya cargadas. Las relaciones son `@ManyToOne`/`@OneToOne` (EAGER por defecto), así que basta con convertir a DTO antes de salir del controlador.
- **Fechas**: `LocalDate` y `LocalTime` se serializan como `"2026-12-14"` y `"09:20:00"`. La zona horaria ya está fijada a `Europe/Madrid` en `application.properties`.
- **Comprobar sin BD**: `./mvnw -DskipTests package` compila; `./mvnw test` (desde B1) pasa sin BD.
