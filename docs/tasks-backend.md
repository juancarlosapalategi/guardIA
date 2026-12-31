# Tareas del backend

Lista de trabajo del backend de guardIA. El cómo y el porqué de cada fase están en [plan-backend.md](plan-backend.md); el contrato de la API, en [arquitectura.md §4.4](arquitectura.md#44-contrato-de-la-api-v1).

## Cómo usar este fichero (también para agentes)

1. Trabajar en la rama `aitor-dev`.
2. Coger la **primera tarea sin marcar** de la fase en curso. No empezar una fase sin cerrar la anterior, salvo que se indique.
3. Antes de dar una tarea por hecha, comprobar su criterio **"Hecho cuando"**. Si la tarea añade o cambia endpoints, también: compila, `./mvnw test` pasa (desde B1.8), está probada en Postman y coincide con arquitectura.md §4.4.
4. Marcar `[x]`. Si queda a medias, usar `[~]` y explicar en el registro qué falta.
5. Si al hacer una tarea aparece trabajo nuevo, añadirlo como tarea en la fase que toque, no hacerlo "de paso".
6. Al terminar la sesión, añadir una línea al [registro](#registro) y actualizar "Fase en curso".
7. No hacer commit ni push sin que lo pida el usuario.

Leyenda: `[ ]` pendiente · `[~]` en curso o a medias · `[x]` hecha

**Fase en curso: B4**

---

## B0. Puesta en orden

- [x] B0.1 Crear la rama `aitor-dev` desde `main`.
- [x] B0.2 Renombrar Zaintzak → guardIA (`groupId`, paquetes del test y de los DTO). Hecho cuando: no queda `zaintzak` en el código y compila.
- [x] B0.3 Documentación: `arquitectura.md`, `plan-backend.md`, `tasks-backend.md`, `README.md`.
- [x] B0.4 `.gitignore` con reglas de Android.
- [x] B0.5 Commit inicial en `aitor-dev`.

## B1. Base de la API

- [x] B1.1 Crear la etiqueta `panel-web-thymeleaf` sobre `8810cef` (y subirla a GitHub cuando lo decida el usuario).
- [x] B1.2 `database/00_usuario.sql`: crear `guardia_java_user` con contraseña de desarrollo y permisos sobre `guardia_java`. Hecho cuando: ejecutando `00` → `01` → `02` en una BD vacía, el backend conecta.
- [x] B1.3 `database/03_datos_prueba.sql`: 6–8 profesores con contraseña común (hash BCrypt, contraseña en claro en un comentario), horarios L–V, disponibilidades con 2–3 candidatos por franja, una ausencia pendiente y otra aceptada con coberturas. Hecho cuando: el script se ejecuta sin errores sobre `01` + `02`, y con la API de B3 cada cobertura tiene al menos un candidato.
- [x] B1.4 `docker-compose.yml` en la raíz con MariaDB que ejecute `database/*.sql` al iniciarse. Documentar en el README. Hecho cuando: `docker compose up -d` deja la BD lista para el backend.
- [x] B1.5 Mover a `GuardiaService.buscarCandidatos(coberturaId, guardiaActualId)` la lógica de candidatos de `GuardiaController.editar`. Revisar los demás controladores web por si tienen lógica que deba ir al servicio.
- [x] B1.6 Retirar Thymeleaf: borrar `controller/*` web, `templates/`, `static/`, las 3 dependencias del `pom.xml` y `spring.thymeleaf.cache`. Hecho cuando: `./mvnw -DskipTests package` compila.
- [x] B1.7 Nueva `SecurityConfig`: HTTP Basic, sin sesión, sin CSRF, reglas por rol (arquitectura.md §4.3).
- [x] B1.8 Tests: eliminar `contextLoads`; añadir un primer test unitario con Mockito. Hecho cuando: `./mvnw test` pasa sin BD.
- [x] B1.9 `exception/NoEncontradoException` y `controller/ApiErrores` (400, 404, validación, JSON mal formado → `{"mensaje": ...}`).
- [x] B1.10 `dto/UsuarioDTO` + `controller/AuthController` con `GET /api/auth/yo`. Borrar los `AusenciaDTO`/`GuardiaDTO` vacíos o rellenarlos en B2. Hecho cuando: 200 con admin y con un profesor (con `profesorId`), 401 sin credenciales o con contraseña mala.
- [x] B1.11 Colección Postman en `docs/postman/` con `baseUrl` y auth Basic a nivel de colección; petición `auth/yo`.
- [x] B1.12 README: cómo levantar BD (Docker o manual), variables de entorno, usuarios de prueba. Avisar al compañero de Android: **login disponible**.

## B2. API zona profesor

- [x] B2.1 DTO de salida: `ProfesorDTO`, `GrupoDTO`, `HorarioDTO`, `AusenciaDTO`, `CoberturaDTO`, `GuardiaDTO` (records con `desde(...)`).
- [x] B2.2 `GuardiaService`: método para las guardias `ASIGNADA` de un profesor.
- [x] B2.3 `ZonaProfesorController`: `GET /api/profesor/horario`, `/guardias`, `/ausencias`.
- [x] B2.4 `NuevaAusenciaDTO` con validación + `POST /api/profesor/ausencias` (201). La `Ausencia` que recibe `AusenciaService.registrar` debe llevar el profesor cargado con `profesorService.buscarPorEmail`, no uno nuevo con solo el id: `registrar` lee `getProfesor().getUsuario().isActivo()` y daría un 500 en vez de un 400.
- [x] B2.5 Postman: carpeta Profesor. Hecho cuando: un profesor crea una ausencia y la ve como `PENDIENTE`; el admin recibe 403 en `/api/profesor/**`.
- [x] B2.6 Avisar al compañero de Android: **zona profesor disponible**.

## B3. API jefatura: día a día

- [x] B3.1 `AusenciaController`: `GET /api/admin/ausencias?estado=`, `POST` (registrar para un profesor), `POST /{id}/aceptar`, `POST /{id}/rechazar`. Montar la `Ausencia` en `AusenciaService` (hoy lo hace `ZonaProfesorController.registrarAusencia`) para que lo reutilicen el POST del profesor y el de jefatura. `profesorId` inexistente → 404; profesor desactivado → 400 «El profesor no está activo» (en B2 no se daba: un usuario desactivado recibe 401). Ordenar las ausencias por fecha y hora (hoy solo por fecha), también las de `/api/profesor/ausencias`.
- [x] B3.2 `GuardiasDelDiaDTO` + `GET /api/admin/guardias?fecha=` (por defecto hoy).
- [x] B3.3 `GET /api/admin/coberturas/{id}/candidatos` y `GET /api/admin/guardias/{id}/candidatos`. Comprobar también que cada cobertura de `03_datos_prueba.sql` tiene al menos un candidato (criterio pendiente de B1.3; con SQL ya se comprobó). Decidir si `buscarCandidatos` rechaza una cobertura que no está `PENDIENTE` o una guardia que no está `ASIGNADA`: el panel web lo comprobaba en el controlador y se pierde en B1.6 (`asignar` y `modificar` sí lo validan al guardar).
- [x] B3.4 `POST /api/admin/guardias` (asignar), `PUT /api/admin/guardias/{id}` (cambiar profesor), `POST /api/admin/guardias/{id}/cancelar`. En `asignar`, `modificar` y `cancelar` de `GuardiaService`, «Cobertura no encontrada», «Guardia no encontrada» y «Profesor no encontrado» siguen siendo `IllegalArgumentException` (400): pasarlas a `NoEncontradoException` (404), como ya hacen los candidatos.
- [x] B3.5 Postman: carpeta Jefatura con el flujo completo. Hecho cuando: ausencia → aceptar → coberturas → candidatos → asignar → el sustituto la ve → cancelar → vuelve a pendiente. Añadir también «candidatos de una guardia cancelada» (400 «La guardia no está asignada»): en B3.3 solo se comprobó con `curl` y un `UPDATE`, porque aún no había `cancelar`.
- [x] B3.6 Avisar al compañero de Android: **ausencias y guardias de jefatura disponibles**.
- [x] B3.7 Al aceptar una ausencia, cancelar las guardias `ASIGNADA` de ese profesor que coincidan con sus horas, en la misma transacción; sus coberturas vuelven a `PENDIENTE`, como al cancelar una guardia. Hoy el profesor conserva la guardia y aparece cubriéndola mientras está ausente (visto en la revisión de B3). Actualizar la fila de `aceptar` en arquitectura.md §4.4 y avisar a Sofía del cambio. Hecho cuando: Laura tiene la guardia de las 09:00 del martes de los datos de prueba, se le acepta una ausencia de 08:00 a 15:00 ese día, la guardia sale de sus guardias y de `guardias`, y la cobertura vuelve a `coberturasPendientes` con candidatos. Una guardia que no coincide con las horas de la ausencia se conserva. Postman cubre los dos casos.

## B4. API jefatura: datos del centro

- [ ] B4.1 Grupos: `GrupoFormDTO` + `GrupoController` (listar, crear, editar, activar, desactivar). Sirve de plantilla para los demás. `activar`/`desactivar` de `GrupoService` y `ProfesorService` ignoran un id inexistente: deben dar 404. También al editar: hoy "Grupo no encontrado" y "Profesor no encontrado" (B4.2) son `IllegalArgumentException` (400) y deben ser `NoEncontradoException`.
- [ ] B4.2 Profesores: `ProfesorFormDTO` + `ProfesorController` (listar, ver, crear, editar con contraseña opcional, activar, desactivar). La respuesta nunca incluye la contraseña. Decidir qué pasa con las guardias `ASIGNADA` y las ausencias pendientes de un profesor que se desactiva: hoy se quedan como están. Al aceptarle una ausencia ya se cancelan las guardias que coinciden (B3.7, `GuardiaService.cancelarPorAusencia`).
- [ ] B4.3 Horarios: `HorarioFormDTO` + `HorarioController` (listar con `?profesorId=`, crear, editar, borrar con 404 si no existe). Buscar profesor y grupo por id y montar la entidad pasa al servicio (hoy lo hace `HorarioController.guardar`), como en `GrupoService.crear`.
- [ ] B4.4 Disponibilidades: `DisponibilidadFormDTO` + `DisponibilidadController` (igual que horarios, también el montaje de la entidad en el servicio).
- [ ] B4.5 Postman: carpeta Centro. Hecho cuando: desde una BD sin datos de prueba se monta un centro mínimo solo por API y el flujo de B3 funciona. Añadir también «registrar ausencia para un profesor desactivado» (400 «El profesor no está activo»): en B3.1 solo se comprobó con `curl`, porque sin `desactivar` no se puede montar en Postman.
- [ ] B4.6 Avisar al compañero de Android: **gestión del centro disponible**.

## B5. Calidad

- [ ] B5.1 Tests de `CoberturaService.generarCoberturas` (día completo, parcial, sin clases).
- [ ] B5.2 Tests de `GuardiaService.puedeRealizarGuardia` (cada motivo de descarte + caso válido).
- [ ] B5.3 Tests de `AusenciaService.registrar` (fin de semana, horas al revés, solape).
- [ ] B5.4 Test `@WebMvcTest` de seguridad (401 / 403 / 200) con `@MockitoBean`.
- [ ] B5.5 Decidir si se permiten ausencias en fechas pasadas y aplicarlo. Fijar también un límite: hoy `0001-01-01` entra y `+10000-01-03` da 500 (MariaDB rechaza la fecha). Y las horas con segundos o fracciones: MariaDB las redondea (`09:00:00.999999999` se guarda como `09:00:01`, pero el POST devuelve la hora sin redondear); truncarlas a minutos o rechazarlas.
- [ ] B5.6 Sustituir `System.out.println` por logger.
- [ ] B5.7 Repasar los mensajes de error que llegan a la app (claros, en español, sin detalles internos). Los 401 y 403 de Spring Security y el 404 de una ruta inexistente no pasan por `ApiErrores`: llegan con el JSON por defecto de Spring (`timestamp`, `status`, `error`, `path`), sin `mensaje`. Decidir si se unifican o si la app se guía solo por el código HTTP en esos casos. Igual pasa con el 405 (método no permitido), el 415 (`Content-Type` que no es JSON) y el 500. Un 500 que puede pasar: si llegan a la vez dos asignaciones de la misma cobertura, MariaDB detecta un bloqueo cruzado (*deadlock*) y deshace una. Nunca quedan dos guardias, pero la deshecha responde 500 en vez de 400 «La cobertura no está pendiente». Además, un número con decimales en un id del cuerpo (`{"profesorId": 1.5}`) se trunca a `1` en vez de dar «Datos con formato incorrecto». Además, con varios errores de validación `ApiErrores` devuelve el primero que da Hibernate Validator, sin un orden fijo (con `{}` sale «Selecciona la hora de fin» en vez de «Selecciona una fecha»).

## B6. Opcionales

- [ ] B6.a Ordenar candidatos por número de guardias, con empates al azar.
- [ ] B6.b Asignación automática al aceptar una ausencia (requiere B6.a).
- [ ] B6.c Endpoint de estadísticas de guardias por profesor.
- [ ] B6.d JWT en lugar de HTTP Basic (coordinar con la app).
- [ ] B6.e Notificaciones push con FCM (cambia la BD; coordinar con la app).
- [ ] B6.f `Dockerfile` del backend y servicio en `docker-compose.yml`.

## B7. Cierre

- [ ] B7.1 Diagrama entidad-relación para la memoria.
- [ ] B7.2 Texto del backend para el apartado 5 de la memoria (arquitectura, seguridad, API, pruebas).
- [ ] B7.3 Capturas de Postman y resultado de los tests.

---

## Registro

Una línea por sesión: qué se hizo, qué decisiones se tomaron y qué queda a medias.

| Fecha | Tareas | Notas |
|---|---|---|
| 2026-12-13 | B0.1–B0.5 | Decidido: todo en la app y retirar Thymeleaf; el backend pasa a ser solo API. La app la desarrolla otra persona en paralelo; el backend es de Aitor. |
| 2026-12-13 | B1.1–B1.3 | Etiqueta `panel-web-thymeleaf` sobre `8810cef` (solo local, sin subir). BD de desarrollo: `00_usuario.sql` (contraseña `guardia_dev`) y `03_datos_prueba.sql` (profesores con `profesor123`, ausencias en fechas relativas), probados en MariaDB 11. Los candidatos se comprobaron con SQL; falta hacerlo con la API (B3.3). Siguiente: B1.4. |
| 2026-12-13 | B1.4 | `docker-compose.yml` con MariaDB 11, puerto 3306 solo en `127.0.0.1`, volumen `datos` y healthcheck (`up -d --wait`). Comprobado desde cero: se ejecutan `00`–`03`, tildes correctas y el backend arranca y valida el esquema. Siguiente: B1.5. |
| 2026-12-13 | B1.5 | `GuardiaService.buscarCandidatos(coberturaId, guardiaActualId)` sustituye al bucle de `GuardiaController.editar`; la comprobación de profesor activo pasa a `AusenciaService.registrar`. Revisados los demás controladores: lo que queda es montaje de entidades y comprobaciones de navegación; anotado en B3.3, B4.1, B4.3 y B4.4. Compila; sin probar en ejecución (el panel se retira en B1.6). Siguiente: B1.6. |
| 2026-12-13 | B1.6 | Retirado el panel web: controladores, `templates/`, `static/`, las 3 dependencias de Thymeleaf y `spring.thymeleaf.cache`. `clean package` sin tests compila. `SecurityConfig` aún apunta a `/login`, que ya no existe: se reescribe en B1.7. Siguiente: B1.7. |
| 2026-12-13 | B1.7 | `SecurityConfig` nueva: HTTP Basic, sin sesión ni CSRF, reglas por rol. Se permite el reenvío interno a `/error`; sin eso un 404 llegaba como 403 (añadido a arquitectura.md §4.3). Compila y probada con `curl` contra una BD temporal (401, 403, 404, usuario desactivado, sin cookies). Siguiente: B1.8. |
| 2026-12-13 | B1.8 | Eliminado `contextLoads` (necesitaba MariaDB). Primer test unitario con Mockito: `HorarioServiceTest` (solape de clases del profesor y clases consecutivas, a través de `guardar`). `./mvnw clean test` pasa. Siguiente: B1.9. |
| 2026-12-13 | B1.9 | `NoEncontradoException`, `ErrorDTO` y `ApiErrores`. Añadido sobre el plan: un parámetro de URL con otro tipo (`?fecha=abc`) también da 400 con `mensaje`. Probado con un test temporal de MockMvc, ya borrado. Siguiente: B1.10. |
| 2026-12-13 | B1.10 | `UsuarioDTO` y `AuthController` con `GET /api/auth/yo`. Borrados `AusenciaDTO` y `GuardiaDTO` vacíos (B2.1 los crea como `record`). `./mvnw clean test` pasa; probado con `curl` contra una BD temporal (admin y profesora 200; sin credenciales y contraseña mala 401). Falta la prueba en Postman, con la colección de B1.11. Siguiente: B1.11. |
| 2026-12-13 | B1.11 | `docs/postman/guardIA.postman_collection.json`: Basic del admin a nivel de colección (`adminPassword` se rellena en Postman, no va a git) y carpeta Auth con `auth/yo` como admin, profesora, sin credenciales y con contraseña mala. Las 4 pasan con `newman` contra una BD temporal; falta importarla en la app Postman. Siguiente: B1.12. |
| 2026-12-13 | B1.12 | README: usuarios de prueba, cómo probar la API y conexión desde la app. `aitor-dev` subida (PR #1) y aviso de «login disponible» enviado al compañero de Android. Todas las tareas de B1 están hechas; siguiente: revisar la fase antes de empezar B2. |
| 2026-12-13 | Revisión B1 | Fase cerrada. `./mvnw clean test` pasa sin BD; `auth/yo` comprobado desde cero contra una BD temporal (`00`→`03`): admin y profesora 200, sin credenciales y contraseña mala 401, 403 cruzado entre zonas, sin cookie de sesión. Anotado en B2.4 cargar el profesor con `buscarPorEmail` y en B5.7 que los 401/403/404 de Spring no llevan `mensaje`. Siguiente: B2.1. |
| 2026-12-16 | B2.1 | `record` de salida `ProfesorDTO`, `GrupoDTO`, `HorarioDTO`, `AusenciaDTO`, `CoberturaDTO` y `GuardiaDTO`, con `desde(...)` y los relacionados anidados como DTO. Campos de `AusenciaDTO` añadidos a arquitectura.md §4.4. `./mvnw clean test` pasa; aún sin endpoints que los usen. Siguiente: B2.2. |
| 2026-12-16 | B2.2 | `GuardiaService.listarAsignadasPorProfesor` sustituye a `listarPorProfesor` (devolvía también las canceladas y ya no lo llamaba nadie); borrado `GuardiaRepository.findByProfesorId`. `./mvnw clean test` pasa; se probará por HTTP en B2.3. Siguiente: B2.3. |
| 2026-12-16 | B2.3 | `ZonaProfesorController` con `GET /api/profesor/horario`, `/guardias` y `/ausencias`. Las guardias salen por fecha (la más reciente primero) y hora. `./mvnw clean test` pasa; probado con `curl` contra una BD temporal: profesora 200 (sin las canceladas), admin 403, sin credenciales 401, usuario `PROFESOR` sin fila en `profesores` 404. Falta la prueba en Postman (B2.5). Siguiente: B2.4. |
| 2026-12-16 | B2.4 | `NuevaAusenciaDTO` y `POST /api/profesor/ausencias` (201). El profesor sale del usuario autenticado; `id`, `estado` y `profesorId` del cuerpo se ignoran. `./mvnw clean test` pasa; probado con `curl` contra una BD temporal: 201 y aparece como `PENDIENTE`; 400 con `mensaje` (faltan datos, formato, observaciones de más de 500, fin de semana, horas al revés, solape); 401 y 403. Falta la prueba en Postman (B2.5). Siguiente: B2.5. |
| 2026-12-16 | B2.5 | Carpeta Profesor en la colección (9 peticiones, con la autenticación de la profesora). La fecha de la nueva ausencia se calcula para que no solape, así que se puede lanzar varias veces; cada ejecución deja una ausencia `PENDIENTE`. La colección entera pasa dos veces seguidas con `newman` contra una BD temporal. Ana no tiene guardias en los datos de prueba: «mis guardias» se comprueba con contenido en B3.5. Siguiente: B2.6. |
| 2026-12-16 | B2.6 | Marcada como hecha. Actualizados el reparto del equipo y la introducción de arquitectura.md. Todas las tareas de B2 están hechas; siguiente: revisar la fase antes de empezar B3. |
| 2026-12-31 | Revisión B2 | Fase cerrada. `./mvnw clean test` pasa sin BD; la colección entera pasa dos veces con `newman` contra una BD temporal (`00`→`03`). Con `curl`: ningún DTO lleva contraseña ni entidades; `id`, `estado`, `profesorId` y `profesor` del cuerpo y `?profesorId=` se ignoran; el admin no entra en `/api/profesor/**` con ninguna variante de la ruta; desactivado 401; sin fila en `profesores` 404; con `open-in-view=false` las guardias salen con la cadena completa, sin las canceladas y en orden. Añadida a Postman «mis guardias» con Laura, que sí tiene una guardia en los datos de prueba (no hace falta esperar a B3.5). Reparto unificado: backend de Aitor y Juan Carlos. Confirmado el aviso de B2.6. Anotado en B3.1 (montar la ausencia en el servicio, 404/400 del `profesorId`, orden por hora), B5.5 (límite de fechas, el 500 con el año 10000 y los segundos) y B5.7 (405, 415, 500 y el orden de los mensajes de validación). Siguiente: B3.1. |
| 2026-12-31 | B3.1 | `AusenciaController` (`GET ?estado=`, `POST`, `aceptar`, `rechazar`) y `NuevaAusenciaAdminDTO`. `AusenciaService.registrar(profesorId, fecha, horas, observaciones)` busca el profesor y monta la ausencia; lo usan los dos POST. Decidido: `estado` que no sea `PENDIENTE`/`ACEPTADA`/`RECHAZADA` → 400 «Estado no válido» (distingue mayúsculas); ausencias por fecha (la más reciente primero) y hora, también las del profesor. «Profesor no encontrado» y «Ausencia no encontrada» → 404. §4.4 aclarado (valores de `estado`, orden, 404/400 del `profesorId`), sin cambiar rutas ni campos. `./mvnw clean test` pasa; probado con `curl` contra una BD temporal (incluido el profesor desactivado, con un `UPDATE`) y carpeta Jefatura en Postman (12 peticiones): la colección entera pasa dos veces con `newman` desde una BD recién creada. No se ha abierto en la app Postman (pendiente para B7.3). Siguiente: B3.2. |
| 2026-12-31 | B3.2 | `GuardiasDelDiaDTO` y `GuardiaController` con `GET /api/admin/guardias?fecha=`; sin fecha, hoy en `Europe/Madrid` (no la zona del equipo). Decidido: `guardias` solo trae las `ASIGNADA` (`GuardiaService.listarAsignadasPorFecha` sustituye a `listarPorFecha`, que nadie usaba); las dos listas por hora y, a la misma hora, por grupo. Aclarado en §4.4. `./mvnw clean test` pasa; probado con `curl` contra una BD temporal: contenido del martes de los datos de prueba, desempate por grupo, guardia cancelada con SQL (sale de `guardias` y su cobertura vuelve a pendientes), sin fecha = hoy (con una ausencia de hoy), `?fecha=` vacío, sábado vacío, fecha mal escrita 400, 401. Carpeta Jefatura: 5 peticiones más; «registrar ausencia para un profesor» pasa a día completo para que al aceptarla siempre genere coberturas. La colección pasa tres veces con `newman` desde una BD recién creada (31/31). Siguiente: B3.3. |
| 2026-12-31 | B3.3 | `GET /api/admin/coberturas/{id}/candidatos` y `GET /api/admin/guardias/{id}/candidatos`. `GuardiaService.buscarCandidatos(coberturaId)` y `buscarCandidatosParaCambiar(guardiaId)` sustituyen a `buscarCandidatos(coberturaId, guardiaActualId)` (nadie la llamaba) y comparten un método privado. Decidido: cobertura que no está `PENDIENTE` → 400 «La cobertura no está pendiente» y guardia que no está `ASIGNADA` → 400 «La guardia no está asignada» (los mensajes de `asignar` y `modificar`; el panel web también lo impedía); inexistente → 404; al cambiar, no sale el profesor que ya tiene la guardia. Aclarado en §4.4. **Criterio de B1.3 cumplido con la API**: con la BD recién creada, cada cobertura de los datos de prueba tiene candidatos (las dos pendientes de Ana, 2 cada una; la de Javier tras aceptarla, 2; la cubierta por Laura, para cambiarla, David). `./mvnw clean test` pasa; probado con `curl` (también la guardia cancelada con un `UPDATE`) y 6 peticiones más en la carpeta Jefatura: la colección pasa dos veces con `newman` desde una BD recién creada (37/37). Sesión cerrada aquí: B3.4–B3.6 en una sesión nueva. Siguiente: B3.4. |
| 2026-12-31 | B3.4 | `AsignarGuardiaDTO`, `CambiarGuardiaDTO` y en `GuardiaController` `POST /api/admin/guardias` (201), `PUT /{id}` y `POST /{id}/cancelar` (204). En `GuardiaService`, «Cobertura/Guardia/Profesor no encontrado(a)» → 404; se comprueba primero el recurso de la ruta o la cobertura y luego el profesor; `modificar` devuelve la guardia. Decidido: cambiar al profesor que ya la tiene → 400 «El profesor ya tiene esta guardia». Errores aclarados en §4.4, sin cambiar rutas ni campos. `./mvnw clean test` pasa; probado con `curl` contra una BD temporal: asignar (201, faltan datos, 404 de cobertura y profesor, cobertura cubierta, no disponible, ausencia sin aceptar y profesor desactivado con un `UPDATE`), el sustituto la ve, cambiar (200, 404, mismo profesor, no disponible, guardia cancelada) y cancelar (204, 404, ya cancelada; la cobertura vuelve a pendientes y se puede reasignar), 401 y 403. Falta Postman (B3.5). Siguiente: B3.5. |
| 2026-12-31 | B3.5 | Carpeta Jefatura: 26 peticiones más con el flujo completo sobre la ausencia de día completo que registra y acepta la propia carpeta: asignar la primera cobertura al primer candidato → el sustituto la ve → candidatos para cambiar → cambiar → el anterior ya no la ve y el nuevo sí → cancelar → el nuevo ya no la ve → la cobertura vuelve a pendientes. Además, los errores de asignar, cambiar y cancelar (404, 400 y 403), «candidatos de una guardia cancelada» y «cambiar una guardia cancelada» (400 «La guardia no está asignada»). Los sustitutos se toman de los candidatos y entran con `profesorPassword`, sin nombres fijos. La colección pasa tres veces seguidas con `newman` sobre la misma BD recién creada (63/63), la tercera con las variables que dejó la segunda, como en la app Postman. Siguiente: B3.6. |
| 2026-12-31 | B3.6 y revisión B3 | Confirmado el aviso de B3.6. `./mvnw clean test` pasa sin BD; la colección pasa tres veces seguidas con `newman` desde una BD temporal recién creada (63/63), sin excepciones en el log. Con `curl`: las 10 rutas de B3 dan 403 a un profesor y 401 sin credenciales; ids no numéricos en la ruta o en el cuerpo → 400 «Datos con formato incorrecto»; aceptar o rechazar una ausencia inexistente → 404 y una ya revisada → 400 (añadido a §4.4, sin cambiar rutas). **Fallo encontrado**: al aceptar la ausencia de un profesor que tiene una guardia asignada a esas horas, conserva la guardia (Laura, martes a las 09:00); las asignaciones nuevas sí lo rechazan. Decidido: B3.7 cancela esas guardias al aceptar, antes de empezar B4. Dos asignaciones simultáneas de la misma cobertura: nunca quedan dos guardias, pero a veces una da 500 por un *deadlock*. Anotado en B5.7 (ese 500 y `profesorId: 1.5` truncado a `1`) y en B4.2 (guardias y ausencias de un profesor que se desactiva). B3 sigue abierta hasta B3.7. Siguiente: B3.7. |
| 2026-12-31 | B3.7 | `GuardiaService.cancelarPorAusencia(ausencia)`: cancela las guardias `ASIGNADA` del profesor en esa fecha cuyas horas coinciden con la ausencia (si el solape es parcial, la guardia entera); comparte con `cancelar` un método privado, así que la cobertura vuelve a `PENDIENTE` igual. `AusenciaService.aceptar` lo llama tras generar las coberturas, en la misma transacción. Fila de `aceptar` en §4.4 y flujo de la introducción de arquitectura.md actualizados. `./mvnw clean test` pasa. **Criterio cumplido** con `curl` desde una BD recién creada: ausencia de Laura de 08:00 a 15:00 el martes → aceptar 204 → la guardia sale de sus guardias y de `guardias`, la cobertura vuelve a `coberturasPendientes` con David de candidato y cancelarla a mano da 400 «ya está cancelada». Postman: 9 peticiones al final de Jefatura sobre la cobertura que deja libre el flujo de B3.5 (no la guardia de Laura, que la colección necesita en cada ejecución): se reasigna al primer sustituto, una ausencia suya de 13:30 a 14:30 conserva la guardia y otra de 08:00 a 13:30 la cancela. La colección pasa tres veces seguidas con `newman` desde una BD recién creada (72/72). Ojo: la contraseña del admin hay que pasarla con `--env-var adminPassword=...`; con `--global-var` gana la variable vacía de la colección y todo da 401. Falta avisar a Sofía del cambio en `aceptar`. B3 cerrada; siguiente: B4.1. |
