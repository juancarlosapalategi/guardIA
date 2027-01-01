# guardIA: plan de arquitectura

Documento guía del proyecto. Describe qué hay, qué se va a construir, cómo se organiza y en qué orden. Se actualiza al final de cada sesión de trabajo (sección [Estado y registro](#9-estado-y-registro)).

**Reparto:**

- Idea: Juan Carlos Apalategui
- Backend: Juan Carlos Apalategui y Aitor Serrano
- Frontend: Sofía Fernández

> Proyecto de aprendizaje del ciclo DAM. La prioridad es que funcione y que sirva para aprender conceptos del grado superior. No es una aplicación empresarial. Ante la duda, gana la opción menos compleja.

---

## 1. Qué es guardIA (alcance actual)

Aplicación **Android** para gestionar las guardias del profesorado de un centro. Todo se hace desde la app, tanto el profesorado como jefatura:

1. Un profesor comunica una ausencia (fecha + tramo horario), o jefatura la registra por él.
2. Jefatura la acepta o la rechaza.
3. Al aceptarla, el sistema cruza la ausencia con el horario del profesor y crea una **cobertura** por cada clase afectada. Si el profesor tenía guardias a esas horas, se cancelan y sus coberturas vuelven a quedar pendientes.
4. Para cada cobertura, el sistema calcula los **candidatos**: profesores activos que en ese tramo tienen una disponibilidad (hora no lectiva), no tienen clase, no están ausentes y no tienen ya otra guardia. La lista sale de menos a más guardias asignadas, con los empates al azar.
5. Jefatura asigna la guardia a un candidato. Puede cambiarla o cancelarla (la cobertura vuelve a quedar pendiente). Si al aceptar la ausencia lo pide, el sistema asigna solo cada cobertura que queda sin cubrir al primer candidato; las que no tienen candidatos quedan pendientes.
6. El profesor consulta su horario, sus guardias y sus ausencias.
7. Jefatura mantiene los datos del centro: profesores, grupos, horarios y disponibilidades.

### Propuesta original frente a lo que se va a hacer

Esta tabla sirve también para el apartado "Limitaciones y prospectiva" de la memoria.

| Funcionalidad de la propuesta | Estado en el alcance actual |
|---|---|
| Comunicar y aceptar ausencias | **Sí** (lógica hecha; API del profesor hecha en B2, la de jefatura en B3; falta la app) |
| Una cobertura por cada clase afectada, también ausencias parciales | **Sí** (hecho en `CoberturaService`) |
| Candidatos según horario y disponibilidad | **Sí** (hecho en `GuardiaService.puedeRealizarGuardia`) |
| Asignación por jefatura, cambio y cancelación | **Sí**, manual |
| App Android en Kotlin + Compose con API REST | **Sí**: es todo el producto |
| Carga de los datos del centro (profesores, grupos, horarios) | **Sí**, desde la app (perfil jefatura) |
| Asignación automática al mejor candidato | **Sí** (B6.b), solo si jefatura lo pide al aceptar (`?asignar=true`): cada cobertura sin cubrir, al primero de la lista de candidatos |
| Desempate por número de guardias hechas / sorteo | **Sí** (B6.a), solo como orden de la lista: de menos a más guardias `ASIGNADA`, los empates al azar |
| Prioridades configurables por tipo de hora no lectiva | Fuera. `disponibilidades.tipo` se guarda pero no ordena |
| Preferencia por tutor del grupo y por etapa | Fuera. La BD no guarda tutor ni etapa del profesor |
| Notificaciones push (FCM) y correo | Opcional (B6.e). Primero, refresco manual |
| Excursiones de varios grupos y varios días | Fuera. Una ausencia = un día y un tramo |
| Reasignación automática si el sustituto falta | Fuera (jefatura cancela y reasigna a mano) |
| Estadísticas | **Sí** (B6.c): recuento de guardias por profesor y rango de fechas |
| Perfil combinado jefatura+docente, perfil portería | Fuera. Solo `ADMIN` y `PROFESOR` |

---

## 2. Visión general

```
┌──────────────────────────┐        HTTP + JSON         ┌──────────────────────────────┐       JDBC      ┌──────────────┐
│ App Android              │  ───────────────────────▶  │ backend (Spring Boot 4)      │  ─────────────▶ │ MariaDB      │
│ Kotlin + Compose         │    /api/**  (HTTP Basic)   │ solo API REST                │                 │ guardia_java │
│ zona profesor            │  ◀───────────────────────  │  controller/ (@RestController)│                 └──────────────┘
│ zona jefatura            │                            │  service/    (lógica)        │
└──────────────────────────┘                            │  repository/ + entity/ (JPA) │
                                                        └──────────────────────────────┘
```

- **Un único cliente: la app.** El backend no genera páginas web; solo expone la API REST que consume la app.
- **Decisión (13/12/2026): se retira el panel web Thymeleaf** que había en la primera versión (fase B1), para no tener dos interfaces que hagan lo mismo. Se conservan sus servicios, repositorios y entidades, que pasan a usarse desde la API. El código web queda guardado en la etiqueta git `panel-web-thymeleaf` por si hace falta consultarlo.
- En la memoria: la app cubre el día a día (profesorado y jefatura, que no están delante de un ordenador) y también la configuración del centro.

---

## 3. Base de datos

Fuente de verdad: [`database/01_estructura.sql`](../database/01_estructura.sql). Hibernate está en `ddl-auto=validate`: **si se cambia la BD hay que cambiar el script SQL y la entidad a la vez**.

```
usuarios 1──1 profesores 1──* horarios *──1 grupos
                         1──* disponibilidades
                         1──* ausencias 1──* coberturas *──1 grupos
                         1──* guardias  *──1 coberturas
```

| Tabla | Para qué | Estados / valores |
|---|---|---|
| `usuarios` | Login. `rol` | `ADMIN`, `PROFESOR` |
| `profesores` | Enlaza un usuario con su horario, guardias, etc. El admin **no** tiene fila aquí | |
| `grupos` | Clases (1A, 2A...) con su `etapa` | `activo` |
| `horarios` | Clases semanales del profesor. `dia_semana` 1 (lunes) a 5 (viernes) | |
| `disponibilidades` | Horas no lectivas en las que puede hacer guardia. `tipo` libre (p. ej. COMPLEMENTARIA, APOYO) | |
| `ausencias` | Un día y un tramo horario | `PENDIENTE` → `ACEPTADA` / `RECHAZADA` |
| `coberturas` | Una por clase afectada, generadas al aceptar | `PENDIENTE` ↔ `CUBIERTA` |
| `guardias` | Asignación de una cobertura a un profesor | `ASIGNADA`, `CANCELADA` |

Los estados son `VARCHAR` con texto fijo. En Java se usan como cadenas (`"PENDIENTE"`...); en la app se usarán igual. No hace falta convertirlos a `enum` en la BD.

Decisión: **no ampliar el modelo de datos** salvo que una fase opcional lo necesite de verdad.

---

## 4. Backend (Spring Boot)

### 4.1 Punto de partida

- Spring Boot 4.2, Java 17, Maven (`mvnw`), MariaDB, Spring Data JPA, Spring Security.
- Paquete raíz `com.guardia.backend`, organizado por capas.
- Variables de entorno necesarias para arrancar: `GUARDIA_DB_PASSWORD` y `GUARDIA_ADMIN_PASSWORD` (esta solo la primera vez: `DatosIniciales` crea `admin@guardia.local`).

**Qué se conserva y qué se retira (B1):**

| Se conserva | Se retira |
|---|---|
| `entity/`, `repository/`, `service/` | `controller/*` actuales (devuelven vistas): `AusenciaController`, `GrupoController`, `LoginController`, `InicioController`... |
| `config/UsuarioDetailsService`, `config/DatosIniciales` | `resources/templates/` y `resources/static/` |
| `config/SecurityConfig` (se reescribe) | Dependencias `spring-boot-starter-thymeleaf`, `thymeleaf-extras-springsecurity6`, `spring-boot-starter-thymeleaf-test` |
| | Login por formulario, sesión y `logout` |

Antes de borrar se crea la etiqueta `panel-web-thymeleaf`. La lógica que hoy está **en los controladores web** y no en los servicios se pasa a los servicios antes de borrarla. El caso conocido: `GuardiaController.editar` calcula los candidatos para cambiar una guardia; pasa a `GuardiaService.buscarCandidatos(coberturaId, guardiaActualId)`.

### 4.2 Estructura objetivo

```
backend/src/main/java/com/guardia/backend/
├── BackendApplication.java
├── config/        SecurityConfig, UsuarioDetailsService, DatosIniciales
├── controller/    @RestController, uno por recurso:
│                  AuthController, ZonaProfesorController,
│                  AusenciaController, GuardiaController, ProfesorController,
│                  GrupoController, HorarioController, DisponibilidadController,
│                  ApiErrores (@RestControllerAdvice)
├── dto/           records de entrada y salida
├── entity/        Entidades JPA (una por tabla)
├── exception/     NoEncontradoException
├── repository/    Interfaces JpaRepository
└── service/       Lógica de negocio (validaciones, generar coberturas, candidatos...)
```

**Reglas:**

1. **Los controladores nunca devuelven entidades**, siempre DTO. `Profesor → Usuario` lleva el hash de la contraseña; si se serializa una entidad, se filtra.
2. DTO como `record` de Java con un método estático de conversión, sin librerías de mapeo:
   ```java
   public record AusenciaDTO(Long id, ProfesorDTO profesor, LocalDate fecha,
                             LocalTime horaInicio, LocalTime horaFin,
                             String observaciones, String estado) {
       public static AusenciaDTO desde(Ausencia a) { ... }
   }
   ```
   Para lo que envía la app se usan records de entrada aparte (`NuevaAusenciaDTO`, `HorarioFormDTO`...), sin `id` ni `estado`.
3. Los controladores solo traducen HTTP ↔ servicio. Validaciones y reglas, en el servicio.
4. Errores: los servicios ya lanzan `IllegalArgumentException` con un mensaje en español. `ApiErrores` la convierte en `400 {"mensaje": "..."}`. Recurso inexistente: `404 {"mensaje": "..."}`. Todos los demás errores (401, 403, 405, 409, 415, 500) llevan el mismo formato: ver §4.4.
5. Fechas y horas en JSON como texto ISO: `"2026-12-14"`, `"09:20:00"`.

### 4.3 Seguridad

Decisión: **HTTP Basic sin sesión**, una sola cadena de seguridad. Es lo más simple que funciona con una app móvil: la app guarda email y contraseña y los manda en cada petición (cabecera `Authorization`).

```java
@Bean
SecurityFilterChain seguridad(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(a -> a
            .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()  // si no, un 404 o 500 llega como 403
            .requestMatchers("/api/admin/**").hasRole("ADMIN")
            .requestMatchers("/api/profesor/**").hasRole("PROFESOR")
            .requestMatchers("/api/**").authenticated()
            .anyRequest().denyAll())
        .httpBasic(Customizer.withDefaults())
        .csrf(c -> c.disable())   // sin sesión ni cookies, CSRF no aplica
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    return http.build();
}
```

En el código real, `httpBasic` y `exceptionHandling` llevan además un *entry point* y un `accessDeniedHandler` propios para que el 401 y el 403 respondan `{"mensaje": "..."}` como el resto de errores (§4.4).

Mejora opcional, solo si sobra tiempo: cambiar a token JWT (`POST /api/auth/login` devuelve un token). Para la memoria basta con explicar por qué se eligió Basic y cuál es su límite (sin HTTPS, la contraseña viaja en claro).

### 4.4 Contrato de la API (v1)

Convención: `GET` lista o consulta, `POST` crea o ejecuta una acción, `PUT` modifica, `DELETE` borra. Las acciones de estado (`aceptar`, `cancelar`, `activar`...) son `POST` sobre una subruta con el nombre de la acción.

**Errores** (todas las rutas): el cuerpo es siempre `{"mensaje": "..."}`, en español y listo para enseñarlo tal cual, salvo URL mal formadas, que rechazan el cortafuegos de Spring Security o Tomcat, o un `Accept` que no admita JSON.

| Código | Cuándo | `mensaje` |
|---|---|---|
| 400 | Regla de negocio o validación (con varios errores, el del primer campo en el orden del formulario) | El de la regla: «Selecciona una fecha», «El grupo ya existe»... |
| 400 | JSON mal formado, o un id o `diaSemana` que no es un entero de verdad (`1.5`, `1e2`, `1.0` o `"1"` entre comillas) | «Datos con formato incorrecto» |
| 401 | Sin credenciales, contraseña mala o usuario desactivado (con la cabecera `WWW-Authenticate`) | «Usuario o contraseña incorrectos» |
| 403 | El rol no puede entrar en esa zona | «No tienes permiso para hacer esto» |
| 404 | Recurso inexistente / ruta que no existe | «Profesor no encontrado»... / «Ruta no encontrada» |
| 405 | Método que la ruta no admite (con la cabecera `Allow`) | «Método no permitido» |
| 409 | Dos peticiones a la vez sobre lo mismo (dos altas con el mismo nombre o correo, dos ediciones del mismo registro). No queda nada a medias; al reintentar llega el 400 de la regla | «Otra persona ha cambiado estos datos a la vez. Vuelve a intentarlo» |
| 415 | Cuerpo que no es `application/json` | «Los datos deben enviarse en JSON» |
| 500 | Fallo del servidor (sin detalles internos) | «Error interno del servidor» |
| Otros | Otros errores de Spring conservan su código (por ejemplo, 406) | Genérico: la app se guía por el código |

**Formatos de entrada** (todas las rutas): las horas se guardan sin segundos (`"09:00:30"` se guarda y se devuelve como `"09:00:00"`). En los textos, los espacios duros (U+00A0, U+2007 y U+202F) se cambian por espacios normales, también los del interior, y se quitan los espacios de los extremos antes de comprobar si están vacíos y su longitud. Las `observaciones` de una ausencia que quedan vacías se guardan como `null`. La contraseña se guarda tal cual.

**Común**

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/api/auth/yo` | `UsuarioDTO {id, nombre, apellidos, email, rol, profesorId}` |

**Zona profesor** (rol `PROFESOR`; siempre sobre el profesor autenticado)

| Método | Ruta | Cuerpo / parámetros | Respuesta |
|---|---|---|---|
| GET | `/api/profesor/horario` | | `[HorarioDTO]` |
| GET | `/api/profesor/guardias` | | `[GuardiaDTO]` (solo `ASIGNADA`) |
| GET | `/api/profesor/ausencias` | | `[AusenciaDTO]` (la más reciente primero; en el mismo día, por hora) |
| POST | `/api/profesor/ausencias` | `{fecha, horaInicio, horaFin, observaciones}` (fecha de lunes a viernes, desde hace 30 días hasta dentro de un año, contando hoy en Madrid) | `201 AusenciaDTO` (fecha fuera de ese margen → 400 «La fecha debe estar entre hace 30 días y dentro de un año») |

**Zona jefatura: día a día** (rol `ADMIN`)

| Método | Ruta | Cuerpo / parámetros | Respuesta |
|---|---|---|---|
| GET | `/api/admin/ausencias` | `?estado=` (opcional): `PENDIENTE`, `ACEPTADA` o `RECHAZADA`; otro valor → 400 | `[AusenciaDTO]` (la más reciente primero; en el mismo día, por hora) |
| POST | `/api/admin/ausencias` | `{profesorId, fecha, horaInicio, horaFin, observaciones}` (mismo margen de fechas que la del profesor) | `201 AusenciaDTO` (`profesorId` inexistente → 404; profesor desactivado o fecha fuera del margen → 400) |
| POST | `/api/admin/ausencias/{id}/aceptar` | `?asignar=true` (opcional; por defecto `false`; un valor que no sea `true` o `false` → 400 «Datos con formato incorrecto») | `204` (genera las coberturas y cancela las guardias `ASIGNADA` del profesor que coinciden con la ausencia: sus coberturas vuelven a `PENDIENTE`; ausencia inexistente → 404; si no está `PENDIENTE` → 400). Con `asignar=true`, además, en la misma operación, asigna cada cobertura que queda sin cubrir (las nuevas y las de las guardias que se acaban de cancelar) al primero de sus candidatos, por hora de inicio y recalculando los candidatos en cada una; las que no tienen candidatos quedan `PENDIENTE`, sin error. La respuesta sigue siendo `204`: lo asignado se ve pidiendo las guardias del día. Si llegan a la vez dos revisiones de la misma ausencia (aceptar o rechazar), una da 204 y la otra 400 «La ausencia ya ha sido revisada»: nunca se generan coberturas repetidas |
| POST | `/api/admin/ausencias/{id}/rechazar` | | `204` (ausencia inexistente → 404; si no está `PENDIENTE` → 400). Con dos revisiones a la vez, como en `aceptar` |
| GET | `/api/admin/guardias` | `?fecha=2026-12-14` (por defecto hoy) | `{coberturasPendientes:[CoberturaDTO], guardias:[GuardiaDTO]}` (`guardias` solo `ASIGNADA`: al cancelar una, su cobertura vuelve a `coberturasPendientes`; las dos listas por hora de inicio) |
| GET | `/api/admin/coberturas/{id}/candidatos` | | `[ProfesorDTO]` (de menos a más guardias `ASIGNADA`; a igual número, al azar: el orden entre empatados puede cambiar de una petición a otra; cobertura inexistente → 404; si no está `PENDIENTE` → 400) |
| POST | `/api/admin/guardias` | `{coberturaId, profesorId}` | `201 GuardiaDTO` (cobertura o profesor inexistente → 404; 400 si la cobertura no está `PENDIENTE`, su ausencia no está `ACEPTADA` o el profesor no está disponible). Si llegan dos asignaciones de la misma cobertura a la vez, una da 201 y la otra 400 «La cobertura no está pendiente» |
| GET | `/api/admin/guardias/{id}/candidatos` | | `[ProfesorDTO]` (para cambiar el profesor; no incluye al que ya la tiene; mismo orden que los de una cobertura; guardia inexistente → 404; si no está `ASIGNADA` → 400) |
| PUT | `/api/admin/guardias/{id}` | `{profesorId}` | `GuardiaDTO` (guardia o profesor inexistente → 404; 400 si la guardia no está `ASIGNADA`, el profesor ya la tiene o no está disponible). Si llegan a la vez un cambio y una cancelación de la misma guardia, se hacen una detrás de otra: si la cancelación va primero, el cambio da 400 «La guardia no está asignada» |
| POST | `/api/admin/guardias/{id}/cancelar` | | `204` (la cobertura vuelve a `PENDIENTE`; guardia inexistente → 404; ya cancelada → 400). Cancelar justo después de un cambio sigue siendo válido (204); con dos cancelaciones a la vez, una da 204 y la otra 400 «La guardia ya está cancelada» |
| GET | `/api/admin/estadisticas/guardias` | `?desde=` y `?hasta=` (opcionales, `2027-01-31`; los dos días entran; cuenta la fecha de la ausencia; si falta uno, ese extremo queda abierto) | `[EstadisticaGuardiasDTO {profesor: ProfesorDTO, guardias}]`: guardias `ASIGNADA` de cada profesor, también los desactivados y los que tienen 0, de más a menos y a igual número por apellidos y nombre. Sin fechas, cuenta todas (las futuras también: son guardias asignadas, no necesariamente ya hechas). `desde` posterior a `hasta` → 400 «La fecha de inicio no puede ser posterior a la de fin» |

**Zona jefatura: datos del centro** (rol `ADMIN`)

| Método | Ruta | Cuerpo / parámetros | Respuesta |
|---|---|---|---|
| GET | `/api/admin/profesores` | | `[ProfesorDTO]` (con `email` y `activo`; nunca la contraseña; por apellidos) |
| GET | `/api/admin/profesores/{id}` | | `ProfesorDTO` (inexistente → 404) |
| POST | `/api/admin/profesores` | `{nombre, apellidos, email, password}` (nombre y apellidos hasta 100 caracteres, correo válido hasta 150, contraseña de hasta 72 **bytes** en UTF-8: con tildes o eñes caben menos caracteres) | `201 ProfesorDTO` (correo ya registrado → 400 «El correo ya está registrado»; sin contraseña → 400 «La contraseña es obligatoria»; de más de 72 bytes → 400 «La contraseña no puede superar los 72 bytes (las tildes y las eñes ocupan 2)») |
| PUT | `/api/admin/profesores/{id}` | `{nombre, apellidos, email, password?}` (vacía o ausente = no cambia; mismo límite de 72 bytes) | `ProfesorDTO` (profesor inexistente → 404; correo de otro usuario → 400; contraseña de más de 72 bytes → 400). Cambiar solo las mayúsculas o las tildes del propio correo es válido |
| POST | `/api/admin/profesores/{id}/activar` · `/desactivar` | | `204` (profesor inexistente → 404). Al desactivar se cancelan sus guardias `ASIGNADA` desde hoy: sus coberturas vuelven a `PENDIENTE`. Sus ausencias pendientes no cambian y deja de poder entrar (401) |
| GET | `/api/admin/grupos` | | `[GrupoDTO]` |
| POST | `/api/admin/grupos` | `{nombre, etapa}` (obligatorios, hasta 50 caracteres; se quitan los espacios de los extremos) | `201 GrupoDTO` (nombre repetido, sin distinguir mayúsculas → 400 «El grupo ya existe») |
| PUT | `/api/admin/grupos/{id}` | `{nombre, etapa}` | `GrupoDTO` (grupo inexistente → 404; nombre de otro grupo → 400). Cambiar solo las mayúsculas o las tildes del propio nombre es válido |
| POST | `/api/admin/grupos/{id}/activar` · `/desactivar` | | `204` (grupo inexistente → 404) |
| GET | `/api/admin/horarios` | `?profesorId=` (opcional; si no existe, lista vacía) | `[HorarioDTO]` (por día y hora de inicio) |
| POST | `/api/admin/horarios` | `{profesorId, grupoId, diaSemana, horaInicio, horaFin, materia}` (todo obligatorio; `diaSemana` de 1 a 5, materia hasta 100 caracteres) | `201 HorarioDTO` (profesor o grupo inexistente → 404; 400 si el día no es válido, las horas están al revés o el profesor o el grupo ya tienen una clase que solapa) |
| PUT | `/api/admin/horarios/{id}` | igual que POST | `HorarioDTO` (horario, profesor o grupo inexistente → 404; mismos 400 que POST) |
| DELETE | `/api/admin/horarios/{id}` | | `204` (horario inexistente → 404; las coberturas ya generadas no cambian) |
| GET | `/api/admin/disponibilidades` | `?profesorId=` (opcional; si no existe, lista vacía) | `[DisponibilidadDTO]` (por día y hora de inicio) |
| POST | `/api/admin/disponibilidades` | `{profesorId, diaSemana, horaInicio, horaFin, tipo}` (todo obligatorio; `diaSemana` de 1 a 5; `tipo` texto libre hasta 50 caracteres) | `201 DisponibilidadDTO` (profesor inexistente → 404; 400 si el día no es válido, las horas están al revés o ya tiene una disponibilidad que solapa) |
| PUT | `/api/admin/disponibilidades/{id}` | igual que POST | `DisponibilidadDTO` (disponibilidad o profesor inexistente → 404; mismos 400 que POST) |
| DELETE | `/api/admin/disponibilidades/{id}` | | `204` (disponibilidad inexistente → 404) |

DTO de salida previstos: `UsuarioDTO`, `ProfesorDTO {id, nombre, apellidos, email, activo}`, `GrupoDTO {id, nombre, etapa, activo}`, `HorarioDTO {id, profesor, grupo, diaSemana, horaInicio, horaFin, materia}`, `DisponibilidadDTO {id, profesor, diaSemana, horaInicio, horaFin, tipo}`, `AusenciaDTO {id, profesor: ProfesorDTO, fecha, horaInicio, horaFin, observaciones, estado}`, `CoberturaDTO {id, ausenciaId, fecha, grupo, materia, horaInicio, horaFin, estado, profesorAusente}`, `GuardiaDTO {id, estado, profesor, cobertura: CoberturaDTO}`, `EstadisticaGuardiasDTO {profesor: ProfesorDTO, guardias}`.

Se prueba con **Postman** (o el cliente HTTP de IntelliJ) antes de empezar la pantalla que lo usa. La colección se guarda en `docs/postman/`.

---

## 5. App Android (Kotlin + Jetpack Compose)

### 5.1 Tecnologías

| Pieza | Elección | Por qué |
|---|---|---|
| Lenguaje / UI | Kotlin + Jetpack Compose + Material 3 | Lo indicado en la propuesta |
| Arquitectura | MVVM: `Screen` (Compose) → `ViewModel` → `Repository` → `Api` | Patrón recomendado por Google y fácil de explicar |
| Red | Retrofit + OkHttp + `converter-kotlinx-serialization` | Estándar; kotlinx.serialization es lo nativo de Kotlin |
| Estado | `StateFlow` en el ViewModel + `collectAsStateWithLifecycle()` | |
| Navegación | Navigation Compose | |
| Sesión | DataStore (Preferences): email, contraseña, rol | Sencillo. No se cifra (proyecto académico; se menciona en limitaciones) |
| Inyección de dependencias | **Manual**: una clase `AppContainer` creada en `Application` | Evita Hilt y su configuración; es lo que enseñan los codelabs oficiales de Compose |
| Fechas | `java.time` (minSdk 26) | Coincide con `LocalDate`/`LocalTime` del backend |

Valores del proyecto: `applicationId = com.guardia.app`, `minSdk = 26`, `targetSdk`/`compileSdk` = el último que ofrezca Android Studio.

### 5.2 Estructura de carpetas

```
android/                              ← proyecto de Android Studio (raíz Gradle)
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/libs.versions.toml         ← versiones de dependencias
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml       ← permiso INTERNET + networkSecurityConfig
        ├── res/xml/network_security_config.xml   ← permitir http a 10.0.2.2 en desarrollo
        └── java/com/guardia/app/
            ├── GuardiaApp.kt                 (Application: crea AppContainer)
            ├── MainActivity.kt               (setContent { GuardiaTheme { GuardiaNavHost() } })
            ├── AppContainer.kt               (crea Retrofit, Api, repositorios)
            ├── data/
            │   ├── remote/
            │   │   ├── GuardiaApi.kt         (interfaz Retrofit con los endpoints de 4.4)
            │   │   ├── AuthInterceptor.kt    (añade la cabecera Basic)
            │   │   └── dto/                  (data class @Serializable, espejo de los DTO Java)
            │   ├── SesionRepository.kt       (DataStore)
            │   ├── AuthRepository.kt
            │   ├── ProfesorRepository.kt     (zona profesor)
            │   ├── GuardiasRepository.kt     (jefatura: ausencias, coberturas, guardias)
            │   └── CentroRepository.kt       (jefatura: profesores, grupos, horarios, disponibilidades)
            └── ui/
                ├── theme/                    (Color, Type, Theme: generado por Android Studio)
                ├── navegacion/               (Rutas.kt, GuardiaNavHost.kt, barras inferiores)
                ├── comun/                    (UiState.kt, PantallaCargando, MensajeError,
                │                              SelectorFecha, SelectorHora, SelectorDia, Desplegable...)
                ├── login/                    (LoginScreen.kt, LoginViewModel.kt)
                ├── profesor/
                │   ├── inicio/               (guardias de hoy)
                │   ├── horario/
                │   ├── guardias/
                │   └── ausencias/            (lista + formulario nueva ausencia)
                └── admin/
                    ├── ausencias/            (lista por estado, aceptar / rechazar, registrar ausencia)
                    ├── guardias/             (día: coberturas pendientes y guardias; asignar / cambiar / cancelar)
                    └── centro/
                        ├── profesores/       (lista + formulario)
                        ├── grupos/           (lista + formulario)
                        ├── horarios/         (lista filtrada por profesor + formulario)
                        └── disponibilidades/ (lista filtrada por profesor + formulario)
```

### 5.3 Patrón de cada pantalla

```kotlin
sealed interface UiState<out T> {
    data object Cargando : UiState<Nothing>
    data class Exito<T>(val datos: T) : UiState<T>
    data class Error(val mensaje: String) : UiState<Nothing>
}

class MisGuardiasViewModel(private val repo: ProfesorRepository) : ViewModel() {
    private val _estado = MutableStateFlow<UiState<List<Guardia>>>(UiState.Cargando)
    val estado = _estado.asStateFlow()
    init { cargar() }
    fun cargar() = viewModelScope.launch {
        _estado.value = UiState.Cargando
        _estado.value = try { UiState.Exito(repo.misGuardias()) }
                        catch (e: Exception) { UiState.Error(mensajeDe(e)) }
    }
}
```

- La pantalla (`@Composable`) solo pinta el estado y llama a funciones del ViewModel; no llama a Retrofit.
- Los repositorios convierten errores HTTP en mensajes legibles: cualquier respuesta de error del backend trae `mensaje` y se puede enseñar tal cual (también el 401, «Usuario o contraseña incorrectos»); sin red → "No se puede conectar con el servidor". Tabla de errores en §4.4.
- Cada lista tiene botón o gesto de "refrescar" (sustituye a las notificaciones push mientras no existan).
- Los formularios de la gestión del centro siguen todos el mismo esquema: pantalla de lista → botón "+" o pulsar un elemento → pantalla de formulario (sirve para crear y para editar) → guardar y volver. Se hace uno bien (grupos, el más simple) y los demás se copian de él.

### 5.4 Pantallas y navegación

Tras el login, `GET /api/auth/yo` devuelve el rol y la app abre una de dos zonas, cada una con su barra inferior:

| Zona | Pestañas | Acciones |
|---|---|---|
| Profesor | Hoy · Horario · Guardias · Ausencias | Nueva ausencia (selector de fecha y horas) |
| Jefatura | Ausencias · Guardias · Centro | **Ausencias**: filtrar por estado, aceptar/rechazar, registrar una para un profesor. **Guardias**: elegir día, asignar candidato a una cobertura, cambiar profesor, cancelar. **Centro**: menú con Profesores, Grupos, Horarios y Disponibilidades (lista + formulario cada uno) |

Los diseños de referencia están en el Figma del equipo (enlace en la memoria).

### 5.5 Conexión con el backend en desarrollo

- Emulador: `BASE_URL = "http://10.0.2.2:8080/api/"` (10.0.2.2 es el `localhost` del PC visto desde el emulador).
- Móvil físico: IP del PC en la red local, y el backend escuchando en esa interfaz.
- La URL se define en `app/build.gradle.kts` con `buildConfigField` para no tenerla repartida por el código.

---

## 6. Repositorio

```
guardIA/
├── README.md               cómo arrancar cada parte
├── docker-compose.yml      MariaDB (con los scripts de database/) y el backend, para desarrollo y demo
├── docs/
│   ├── arquitectura.md     este documento (compartido backend / app)
│   ├── plan-backend.md     cómo se construye el backend, por fases
│   ├── tasks-backend.md    lista de tareas del backend y registro de sesiones
│   └── postman/            colección de pruebas de la API (fase B1)
├── database/
│   ├── 00_usuario.sql      CREATE USER guardia_java_user + GRANT
│   ├── 01_estructura.sql
│   ├── 02_datos_iniciales.sql
│   └── 03_datos_prueba.sql profesores, horarios, disponibilidades y ausencias de ejemplo
├── backend/                Spring Boot (Maven), solo API REST; Dockerfile para ejecutarlo en Docker
└── android/                (por crear) proyecto Android Studio
```

### Ramas y commits

- `main`: estable. Se integra por Pull Request en GitHub.
- `aitor-dev`: rama de trabajo de Aitor, sale de `main`.
- Etiqueta `panel-web-thymeleaf`: último estado con el panel web, antes de retirarlo.
- Commits pequeños, en español y en imperativo: "Añade endpoint de mis guardias".

### Convenciones de código

- Nombres de dominio **en español**, como el backend existente: `Ausencia`, `Cobertura`, `listarPorProfesor`, `aceptar`. Los sufijos técnicos se dejan en inglés (`Repository`, `ViewModel`, `Screen`, `DTO`).
- Java: inyección por constructor (como ya se hace), validaciones en el servicio, no en el controlador.
- Kotlin: estilo oficial de Android Studio; un archivo por pantalla y su ViewModel en la misma carpeta.

---

## 7. Hoja de ruta

Dos líneas de trabajo **en paralelo**. Cada fase del backend desbloquea las pantallas de la app que la usan, aunque la app puede adelantarse programando contra el contrato (§4.4).

### Backend (Aitor y Juan Carlos): detalle en [plan-backend.md](plan-backend.md) y [tasks-backend.md](tasks-backend.md)

| Fase | Contenido | Desbloquea en la app |
|---|---|---|
| B0 | Puesta en orden (hecha) | |
| B1 | Base de la API: retirar Thymeleaf, seguridad, errores, datos de prueba, Docker, `GET /api/auth/yo` | A1 (login) |
| B2 | API zona profesor | A2 |
| B3 | API jefatura: ausencias y guardias | A3 |
| B4 | API jefatura: datos del centro | A4 |
| B5 | Calidad: tests, errores, Postman completo | |
| B6 | Opcionales: orden de candidatos, asignación automática, estadísticas, JWT, push, despliegue | |
| B7 | Cierre: material para la memoria | |

### App Android (Sofía Fernández)

| Fase | Contenido | Necesita |
|---|---|---|
| A0 | Crear el proyecto en `android/` con la plantilla *Empty Activity (Compose)*; dependencias; `AppContainer`; tema; navegación por rol | |
| A1 | Login contra `/api/auth/yo` y sesión en DataStore | B1 |
| A2 | Zona profesor: Hoy, Horario, Guardias, Ausencias + nueva ausencia | B2 |
| A3 | Jefatura día a día: Ausencias (aceptar, rechazar, registrar) y Guardias (asignar, cambiar, cancelar) | B3 |
| A4 | Jefatura, pestaña Centro: Grupos (plantilla), Profesores, Horarios, Disponibilidades | B4 |
| A5 | Pulido: errores, estados vacíos, validaciones, iconos | |
| A6 | Opcionales que tengan parte en la app (estadísticas, push) | B6 |

### Final común

Capturas, README final y apartado 5 de la memoria a partir de este documento.

---

## 8. Pendientes y observaciones del código actual

Detectados al revisar el repositorio (13/12/2026). No bloquean nada salvo que se indique.

- [x] El test y los DTO estaban en el paquete `com.zaintzak.backend` y el `groupId` era `com.zaintzak` → corregido a `com.guardia`. El test de contexto no podía encontrar `BackendApplication` desde el paquete antiguo.
- [x] El test `contextLoads` necesitaba una BD MariaDB levantada y `GUARDIA_ADMIN_PASSWORD`; sin ellas, `mvnw test` fallaba → eliminado y sustituido por tests unitarios sin BD (B1.8).
- [x] No había script para crear el usuario `guardia_java_user` de la BD → `database/00_usuario.sql` (B1.2).
- [x] `02_datos_iniciales.sql` solo tiene grupos; sin profesores, horarios y disponibilidades de prueba no se puede probar el flujo → `03_datos_prueba.sql` (B1.3).
- [x] Lógica de candidatos para "cambiar guardia" metida en `GuardiaController.editar` (web) → `GuardiaService.buscarCandidatos(coberturaId, guardiaActualId)` (B1.5).
- [x] `GuardiaService.listarPorProfesor` devolvía también las guardias `CANCELADA` → sustituido por `listarAsignadasPorProfesor` (B2.2).
- [x] `buscarCandidatos` devolvía los candidatos sin ningún orden → de menos a más guardias `ASIGNADA`, con los empates al azar (B6.a).
- [x] Se podían registrar ausencias en cualquier fecha: el año 0001 entraba y uno posterior a 9999 daba 500 → desde hace 30 días hasta dentro de un año (B5.5).
- [x] `HorarioService.eliminar` y `DisponibilidadService.eliminar` borraban sin comprobar que existe el registro → ahora 404 (B4.3 y B4.4).
- [x] `spring.jpa.open-in-view=false`: los DTO deben construirse dentro del servicio o con relaciones ya cargadas. Todas las relaciones son `@ManyToOne`/`@OneToOne` (carga EAGER por defecto) → comprobado en la revisión de B2: `GuardiaDTO` sale con la cadena completa (cobertura, ausencia, profesores y grupo) sin errores.

---

## 9. Estado y registro

- **Backend:** fase en curso y registro detallado en [tasks-backend.md](tasks-backend.md).
- **App:** pendiente de empezar (A0).

Decisiones de arquitectura:

| Fecha | Decisión |
|---|---|
| 2026-12-13 | Todo se hace en la app, también la gestión del centro. Se retira el panel web Thymeleaf y el backend queda como API REST pura. |
| 2026-12-13 | Seguridad de la API con HTTP Basic sin sesión (JWT queda como opcional). |
| 2026-12-13 | Reparto: backend y BD → Aitor; app Android → otra persona, en paralelo. |
| 2026-12-16 | Reparto actualizado (sustituye al anterior): backend y BD → Aitor y Juan Carlos; app Android → Sofía Fernández. |
| 2027-01-01 | Todos los errores de la API responden `{"mensaje": "..."}`, también 401, 403, 404 de ruta, 405, 415 y 500; las peticiones simultáneas que chocan dan 409 (§4.4). |
| 2027-01-01 | La asignación automática (B6.b) solo se hace si jefatura la pide al aceptar una ausencia (`?asignar=true`). Sin el parámetro, `aceptar` sigue como antes y las coberturas quedan pendientes; la app puede añadir la opción cuando quiera. |
| 2027-01-01 | El backend también se ejecuta en Docker (B6.f): `docker compose up -d --wait` levanta la BD y el backend, sin instalar Java; `docker compose up -d --wait db`, solo la BD, para desarrollar con `mvnw`. Contraseña del administrador fija en el compose (`admin123`), solo para desarrollo, como las de la BD. La API no cambia. |
