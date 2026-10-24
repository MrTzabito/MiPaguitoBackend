# MiPaguito · Especificación del backend (Spring Boot + MySQL)

Oct 23, 2026 · @BatallaDev

## Resumen y reglas de negocio

El backend de MiPaguito es un API REST en Spring Boot 3 con MySQL 8. Reemplaza al simulador del frontend sin cambiar el contrato: JSON en snake\_case, errores `{detail}` y rutas bajo `/api`. Tiene tres roles: **admin** (la plataforma), **titular** (dueño del negocio) y **trabajador** (atiende y valida pagos).

Reglas que el backend debe garantizar, no solo la UI:

1. **Todo pago registrado es real.** Solo entra por el celular del dueño, autenticado como dispositivo del negocio. Ningún usuario crea pagos a mano.
2. **Cada pago guarda solo** cliente, código de seguridad (3 dígitos), monto y fecha. La validación (quién y cuándo) la agrega el sistema.
3. **El trabajador no ve las ventas.** No puede listar pagos ni totales del negocio. Solo envía un código y recibe la respuesta para ese pago, más su propio historial del día.
4. **Un pago se valida una sola vez.** Un segundo intento responde "ya validado" con quién y a qué hora.
5. **Solo pagos del día.** El trabajador valida y ve únicamente pagos de hoy, en hora de Lima (America/Lima, UTC−5).
6. **Cierre de caja en la app.** Antes de cerrar caja, el trabajador revisa sus validaciones del día y vuelve a confirmarlas una por una. El backend no guarda cierres; solo responde esas consultas.
7. **Límite del plan.** Un negocio no puede tener más trabajadores activos que `max_trabajadores` de su plan.
8. **Acceso del negocio.** Con suscripción vencida o cuenta suspendida, titular y trabajadores reciben 403 con el código `suscripcion_vencida` o `cuenta_suspendida`.

## Stack y estructura del proyecto

Recomiendo Java 21, Spring Boot 3.x y MySQL 8, con paquetes por módulo igual que el frontend. Así cada pantalla tiene su contraparte fácil de ubicar.

| Necesidad | Dependencia |
| --- | --- |
| API REST y validación | `spring-boot-starter-web`, `spring-boot-starter-validation` |
| Persistencia | `spring-boot-starter-data-jpa`, `mysql-connector-j` |
| Migraciones | `flyway-core`, `flyway-mysql` |
| Seguridad y JWT | `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` (firma HS256 con `NimbusJwtEncoder`) |
| Límite de intentos | `bucket4j-core` o un contador simple en BD |
| Correo (recuperar contraseña) | `spring-boot-starter-mail` |
| Documentación | `springdoc-openapi-starter-webmvc-ui` (Swagger en `/api/docs`) |
| Pruebas | `spring-boot-starter-test`, Testcontainers MySQL |
| Menos código repetido | Lombok y MapStruct (opcionales) |

Estructura de paquetes sugerida:

```text
pe.mipaguito
├── compartido/          config (Jackson, CORS, reloj Lima), errores (ErrorApi, @RestControllerAdvice), seguridad (JWT, filtros)
├── autenticacion/       login, refresh, logout, /auth/me, cambiar y recuperar contraseña
├── negocios/            CRUD del admin, /negocios/mio del titular
├── planes/
├── suscripciones/       renovaciones y estado de acceso
├── trabajadores/        alta, edición, activar/desactivar, límite del plan
├── pagos/               consulta del titular
├── ingesta/             dispositivos del dueño y POST de pagos desde el celular
├── validaciones/        validar código, historial del día y re-confirmación
├── notificaciones/
├── reportes/            panel del admin
├── auditoria/
└── configuracion/       ajustes de la plataforma
```

Dentro de cada módulo: `web/` (controladores y DTOs), `aplicacion/` (servicios con `@Transactional`), `dominio/` (entidades y reglas) y `persistencia/` (repositorios JPA). La configuración clave de `application.yml`:

```yaml
server.servlet.context-path: /api
spring:
  jackson:
    property-naming-strategy: SNAKE_CASE
    default-property-inclusion: always   # el frontend espera null, no campos ausentes
    time-zone: UTC
  jpa:
    open-in-view: false
    hibernate.ddl-auto: validate         # el esquema lo maneja Flyway
    properties.hibernate.jdbc.time_zone: UTC
mipaguito:
  zona-horaria: America/Lima
  jwt.acceso-minutos: 15
  jwt.refresh-dias: 30
  cors.origenes: http://localhost:5173, https://app.mipaguito.pe
```

## Modelo de datos

Son 12 tablas. Todo cuelga de `negocios`, salvo los planes y la configuración de la plataforma. Tres decisiones que conviene fijar antes de crear el esquema:

- **IDs como UUID en `CHAR(36)`.** El frontend trata todos los ids como texto, y un UUID no deja adivinar otros pagos cambiando un número en la URL.
- **Trabajador = usuario con rol `trabajador`.** No hay tabla aparte: el teléfono y el estado activo viven en `usuarios`. El `id` del trabajador que ve el titular es el mismo `usuarios.id`.
- **La validación vive en la fila del pago** (`validado_por`, `validado_el`). Es 1 a 1 y una sola vez, y un `UPDATE ... WHERE validado_por IS NULL` lo garantiza sin bloqueos extra.

```mermaid
erDiagram
    planes ||--o{ suscripciones : plan_id
    negocios ||--o{ suscripciones : negocio_id
    negocios ||--o{ usuarios : negocio_id
    negocios ||--o{ dispositivos : negocio_id
    negocios ||--o{ pagos : negocio_id
    negocios ||--o{ notificaciones : negocio_id
    dispositivos ||--o{ pagos : dispositivo_id
    usuarios |o--o{ pagos : validado_por
    pagos |o--o{ notificaciones : pago_id
    notificaciones ||--o{ notificaciones_leidas : notificacion_id
    usuarios ||--o{ notificaciones_leidas : usuario_id
    usuarios ||--o{ refresh_tokens : usuario_id
    usuarios ||--o{ codigos_recuperacion : usuario_id
    usuarios |o--o{ auditoria : usuario_id
```

Cada línea es una clave foránea y su etiqueta es la columna. `configuracion` es una tabla suelta de una sola fila.

| Tabla | Para qué sirve | Campos clave |
| --- | --- | --- |
| `planes` | Catálogo que vende el admin | `precio`, `max_trabajadores`, `duracion_dias`, `activo` |
| `negocios` | Cada titular y su negocio | `ruc` (único), datos del titular, `activo` (suspensión) |
| `usuarios` | Admin, titulares y trabajadores | `rol`, `identificador` (correo o usuario, único), `contrasena_hash`, `negocio_id`, `activo` |
| `suscripciones` | Historial de renovaciones | `negocio_id`, `plan_id`, `inicio`, `fin`, `monto`, `registrado_por` |
| `dispositivos` | Celular del dueño que envía los pagos | `token_hash`, `celular_enmascarado`, `titular_cuenta`, `ultimo_uso` |
| `pagos` | Cada Yape recibido | `nombre_pagador`, `codigo_seguridad`, `monto`, `fecha`, `dia_local`, `validado_por`, `validado_el` |
| `notificaciones` | Avisos del titular (pago nuevo, suscripción, acceso) | `tipo`, `titulo`, `texto`, `pago_id` |
| `notificaciones_leidas` | Quién leyó qué | (`notificacion_id`, `usuario_id`) |
| `refresh_tokens` | Sesiones abiertas y su rotación | `token_hash`, `expira_el`, `revocado_el` |
| `codigos_recuperacion` | Recuperar contraseña | `codigo_hash`, `expira_el`, `intentos`, `usado_el` |
| `auditoria` | Acciones del admin y accesos | `accion`, `detalle`, `tipo` |
| `configuracion` | Ajustes de la plataforma (una sola fila) | soporte, días de aviso, interruptores de avisos |

`pagos.dia_local` es la fecha del pago en hora de Lima. La calcula el backend al registrar el pago. Con ella, "pagos de hoy" es un filtro por índice y no depende de la zona horaria del servidor.

## Script MySQL

Este script va como la primera migración de Flyway (`src/main/resources/db/migration/V1__esquema_inicial.sql`). Usa MySQL 8, InnoDB y `utf8mb4`. Las fechas y horas se guardan en UTC con milisegundos; los montos son `DECIMAL`, nunca `DOUBLE`.

```sql
SET NAMES utf8mb4;

CREATE TABLE planes (
  id               CHAR(36)      NOT NULL PRIMARY KEY,
  nombre           VARCHAR(60)   NOT NULL,
  precio           DECIMAL(8,2)  NOT NULL,
  max_trabajadores SMALLINT      NOT NULL,
  duracion_dias    SMALLINT      NOT NULL DEFAULT 30,
  descripcion      VARCHAR(255)  NOT NULL DEFAULT '',
  activo           BOOLEAN       NOT NULL DEFAULT TRUE,
  creado_el        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uq_planes_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE negocios (
  id               CHAR(36)      NOT NULL PRIMARY KEY,
  nombre           VARCHAR(120)  NOT NULL,
  rubro            VARCHAR(60)   NOT NULL,
  distrito         VARCHAR(80)   NOT NULL,
  direccion        VARCHAR(200)  NOT NULL,
  ruc              CHAR(11)      NOT NULL,
  titular_nombre   VARCHAR(120)  NOT NULL,
  titular_telefono VARCHAR(20)   NOT NULL,
  titular_email    VARCHAR(160)  NOT NULL,
  activo           BOOLEAN       NOT NULL DEFAULT TRUE,
  creado_el        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uq_negocios_ruc (ruc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE usuarios (
  id                      CHAR(36)     NOT NULL PRIMARY KEY,
  negocio_id              CHAR(36)     NULL,              -- NULL solo para admin
  rol                     ENUM('admin','titular','trabajador') NOT NULL,
  nombre                  VARCHAR(120) NOT NULL,
  identificador           VARCHAR(160) NOT NULL,          -- correo (admin, titular) o usuario (trabajador)
  contrasena_hash         VARCHAR(100) NOT NULL,          -- BCrypt
  telefono                VARCHAR(20)  NULL,
  cargo                   VARCHAR(60)  NULL,              -- solo admin: "Dueño", "Comercial"
  activo                  BOOLEAN      NOT NULL DEFAULT TRUE,
  debe_cambiar_contrasena BOOLEAN      NOT NULL DEFAULT FALSE,
  ultimo_acceso           DATETIME(3)  NULL,
  creado_el               DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uq_usuarios_identificador (identificador),
  KEY ix_usuarios_negocio_rol (negocio_id, rol, activo),
  CONSTRAINT fk_usuarios_negocio FOREIGN KEY (negocio_id) REFERENCES negocios(id),
  CONSTRAINT ck_usuarios_negocio CHECK ((rol = 'admin') = (negocio_id IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE suscripciones (
  id             CHAR(36)     NOT NULL PRIMARY KEY,
  negocio_id     CHAR(36)     NOT NULL,
  plan_id        CHAR(36)     NOT NULL,
  inicio         DATE         NOT NULL,
  fin            DATE         NOT NULL,
  monto          DECIMAL(8,2) NOT NULL,                   -- precio cobrado, aunque el plan cambie después
  registrado_por CHAR(36)     NOT NULL,
  creado_el      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY ix_suscripciones_negocio_fin (negocio_id, fin),
  CONSTRAINT fk_suscripciones_negocio FOREIGN KEY (negocio_id) REFERENCES negocios(id),
  CONSTRAINT fk_suscripciones_plan    FOREIGN KEY (plan_id)    REFERENCES planes(id),
  CONSTRAINT fk_suscripciones_admin   FOREIGN KEY (registrado_por) REFERENCES usuarios(id),
  CONSTRAINT ck_suscripciones_fechas  CHECK (fin > inicio)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE dispositivos (
  id                  CHAR(36)     NOT NULL PRIMARY KEY,
  negocio_id          CHAR(36)     NOT NULL,
  nombre              VARCHAR(80)  NOT NULL,              -- "Celular de Rosa"
  token_hash          CHAR(64)     NOT NULL,              -- SHA-256 del token del dispositivo
  celular_enmascarado VARCHAR(20)  NULL,                  -- "*** *** 412"
  titular_cuenta      VARCHAR(120) NULL,                  -- nombre de la cuenta Yape
  activo              BOOLEAN      NOT NULL DEFAULT TRUE,
  ultimo_uso          DATETIME(3)  NULL,
  creado_el           DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uq_dispositivos_token (token_hash),
  KEY ix_dispositivos_negocio (negocio_id, activo),
  CONSTRAINT fk_dispositivos_negocio FOREIGN KEY (negocio_id) REFERENCES negocios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE pagos (
  id               CHAR(36)      NOT NULL PRIMARY KEY,
  negocio_id       CHAR(36)      NOT NULL,
  dispositivo_id   CHAR(36)      NOT NULL,
  id_externo       VARCHAR(100)  NOT NULL,                -- id que manda el celular, para no duplicar
  nombre_pagador   VARCHAR(120)  NULL,                    -- NULL = "Sin nombre"
  codigo_seguridad CHAR(3)       NOT NULL,
  monto            DECIMAL(10,2) NOT NULL,
  fecha            DATETIME(3)   NOT NULL,                -- UTC, hora del Yape
  dia_local        DATE          NOT NULL,                -- fecha en America/Lima
  validado_por     CHAR(36)      NULL,
  validado_el      DATETIME(3)   NULL,
  creado_el        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uq_pagos_externo (negocio_id, id_externo),
  KEY ix_pagos_codigo_hoy (negocio_id, dia_local, codigo_seguridad),
  KEY ix_pagos_negocio_fecha (negocio_id, fecha),
  KEY ix_pagos_validador_dia (validado_por, dia_local),
  CONSTRAINT fk_pagos_negocio     FOREIGN KEY (negocio_id)     REFERENCES negocios(id),
  CONSTRAINT fk_pagos_dispositivo FOREIGN KEY (dispositivo_id) REFERENCES dispositivos(id),
  CONSTRAINT fk_pagos_validador   FOREIGN KEY (validado_por)   REFERENCES usuarios(id),
  CONSTRAINT ck_pagos_codigo      CHECK (codigo_seguridad REGEXP '^[0-9]{3}$'),
  CONSTRAINT ck_pagos_monto       CHECK (monto > 0),
  CONSTRAINT ck_pagos_validacion  CHECK ((validado_por IS NULL) = (validado_el IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE notificaciones (
  id         CHAR(36)     NOT NULL PRIMARY KEY,
  negocio_id CHAR(36)     NOT NULL,
  tipo       ENUM('pago_nuevo','suscripcion','acceso') NOT NULL,
  titulo     VARCHAR(120) NOT NULL,
  texto      VARCHAR(255) NOT NULL,
  pago_id    CHAR(36)     NULL,
  creado_el  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY ix_notificaciones_negocio_fecha (negocio_id, creado_el),
  CONSTRAINT fk_notificaciones_negocio FOREIGN KEY (negocio_id) REFERENCES negocios(id),
  CONSTRAINT fk_notificaciones_pago    FOREIGN KEY (pago_id)    REFERENCES pagos(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE notificaciones_leidas (
  notificacion_id CHAR(36)    NOT NULL,
  usuario_id      CHAR(36)    NOT NULL,
  leida_el        DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (notificacion_id, usuario_id),
  CONSTRAINT fk_leidas_notificacion FOREIGN KEY (notificacion_id) REFERENCES notificaciones(id) ON DELETE CASCADE,
  CONSTRAINT fk_leidas_usuario      FOREIGN KEY (usuario_id)      REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE refresh_tokens (
  id             CHAR(36)     NOT NULL PRIMARY KEY,
  usuario_id     CHAR(36)     NOT NULL,
  token_hash     CHAR(64)     NOT NULL,                  -- SHA-256; el token real solo lo tiene el cliente
  familia        CHAR(36)     NOT NULL,                  -- misma familia = misma sesión rotada
  expira_el      DATETIME(3)  NOT NULL,
  revocado_el    DATETIME(3)  NULL,
  usado_el       DATETIME(3)  NULL,                      -- se marca al rotar
  agente         VARCHAR(200) NULL,                      -- navegador o app
  creado_el      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uq_refresh_hash (token_hash),
  KEY ix_refresh_usuario (usuario_id, revocado_el),
  KEY ix_refresh_familia (familia),
  CONSTRAINT fk_refresh_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE codigos_recuperacion (
  id          CHAR(36)    NOT NULL PRIMARY KEY,
  usuario_id  CHAR(36)    NOT NULL,
  codigo_hash CHAR(64)    NOT NULL,                      -- código de 6 dígitos, hasheado
  intentos    TINYINT     NOT NULL DEFAULT 0,
  expira_el   DATETIME(3) NOT NULL,                      -- 10 minutos
  usado_el    DATETIME(3) NULL,
  creado_el   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY ix_recuperacion_usuario (usuario_id, creado_el),
  CONSTRAINT fk_recuperacion_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE auditoria (
  id             CHAR(36)     NOT NULL PRIMARY KEY,
  usuario_id     CHAR(36)     NULL,
  usuario_nombre VARCHAR(120) NOT NULL,                  -- se copia por si el usuario cambia de nombre
  accion         VARCHAR(80)  NOT NULL,                  -- "Renovó suscripción"
  detalle        VARCHAR(255) NOT NULL,
  tipo           ENUM('crear','editar','renovar','desactivar','activar','acceso') NOT NULL,
  creado_el      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY ix_auditoria_fecha (creado_el),
  CONSTRAINT fk_auditoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE configuracion (
  id                     TINYINT     NOT NULL PRIMARY KEY DEFAULT 1,
  soporte_correo         VARCHAR(160) NOT NULL,
  soporte_whatsapp       VARCHAR(20)  NOT NULL,
  dias_aviso_vencimiento TINYINT      NOT NULL DEFAULT 5,
  dias_gracia            TINYINT      NOT NULL DEFAULT 0,
  aviso_por_vencer       BOOLEAN      NOT NULL DEFAULT TRUE,
  aviso_vencida          BOOLEAN      NOT NULL DEFAULT TRUE,
  aviso_titular_nuevo    BOOLEAN      NOT NULL DEFAULT FALSE,
  actualizado_el         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT ck_configuracion_una_fila CHECK (id = 1),
  CONSTRAINT ck_configuracion_dias     CHECK (dias_aviso_vencimiento IN (3,5,7))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO configuracion (id, soporte_correo, soporte_whatsapp) VALUES (1, 'soporte@mipaguito.pe', '987 000 111');
```

Una segunda migración (`V2__datos_iniciales.sql`) crea los planes de venta y el primer admin. La contraseña del admin se carga ya hasheada con BCrypt; nunca en texto plano.

## Autenticación y roles

Cada sesión usa dos tokens. El **token de acceso** es un JWT de 15 minutos que va en `Authorization: Bearer`. El **refresh token** es un valor aleatorio de 30 días, guardado hasheado en `refresh_tokens`, que viaja en una cookie `HttpOnly`.

**Token de acceso (JWT, HS256).** Claims: `sub` (id del usuario), `rol`, `negocio_id` (o `null`), `iat`, `exp`. La clave de firma sale de una variable de entorno de al menos 32 bytes, nunca del repositorio.

**Refresh token.** Son 32 bytes aleatorios en Base64URL y en BD solo se guarda su SHA-256. Viaja en la cookie `mp_refresh` con `HttpOnly; Secure; SameSite=Strict; Path=/api/auth`, así el JavaScript del frontend nunca lo lee.

- **Rotación:** cada `POST /auth/refresh` marca el token usado y entrega uno nuevo de la misma `familia`.
- **Reuso = robo:** si llega un refresh ya usado, se revoca toda su familia y el usuario vuelve a iniciar sesión.
- **Corte inmediato:** al desactivar un trabajador o suspender un negocio se revocan sus refresh tokens. Como el JWT dura hasta 15 minutos, el filtro de seguridad también revisa `usuarios.activo` y el acceso del negocio en cada petición, con una caché de 60 segundos (Caffeine).
- **Contraseñas:** BCrypt con costo 12. Al crear un trabajador con clave temporal se marca `debe_cambiar_contrasena`.

**Acceso del negocio.** Se calcula en cada petición de titular o trabajador:

| Condición | `acceso` | Qué puede hacer |
| --- | --- | --- |
| `negocios.activo = false` | `cuenta_suspendida` | Solo `/auth/*`, `/negocios/mio` y ver suscripciones y notificaciones |
| Última suscripción con `fin` < hoy (Lima) + `dias_gracia` | `suscripcion_vencida` | Igual que arriba |
| Sin suscripciones | `suscripcion_vencida` | Igual que arriba |
| Si no | `activo` | Todo lo de su rol |

Si el acceso no es `activo`, el resto de rutas responde `403` con `{"detail":{"code":"suscripcion_vencida","message":"..."}}`. El frontend ya muestra la pantalla correcta con ese código.

**Permisos por rol.** En Spring se declaran con `@PreAuthorize("hasRole('TITULAR')")` en cada controlador. El filtro de negocio va aparte.

| Recurso | admin | titular | trabajador |
| --- | --- | --- | --- |
| Negocios, planes, suscripciones (gestión), reportes, auditoría, configuración | Sí | No | No |
| Mi negocio, mis suscripciones, trabajadores, dispositivos | No | Sí | No |
| Pagos (lista, detalle, totales) | No | Sí | **No** |
| Notificaciones | No | Sí | No |
| Validar código, mis validaciones de hoy | No | No | Sí |
| Perfil, cambiar contraseña, cerrar sesión | Sí | Sí | Sí |

Toda consulta de titular o trabajador filtra por el `negocio_id` del token, nunca por uno que venga en la URL o en el cuerpo.

## Convenciones del API

El contrato es el que ya usa el frontend, así que no hay que cambiar nada del lado del cliente salvo el refresh token.

- **Base:** `/api`. En desarrollo, Vite hace de proxy (`VITE_API_PROXY=http://localhost:8080`).
- **JSON en snake\_case:** `nombre_pagador`, `codigo_seguridad`. Los campos sin valor van como `null`, no se omiten.
- **Fechas:** `fecha` y `*_el` son instantes ISO-8601 en UTC con `Z` (`2026-10-23T14:05:12.345Z`) y en Java son `Instant`. `inicio` y `fin` de suscripción también salen como instante (medianoche de Lima en UTC), porque así los lee el frontend.
- **Montos:** número JSON con 2 decimales (`18.5`). En Java son `BigDecimal`.
- **IDs:** siempre texto (UUID).
- **Respuestas vacías:** `204 No Content` en logout, cambiar contraseña, marcar leídas y restablecer.
- **Creación:** `201 Created` con el recurso creado en el cuerpo.

**Errores.** Un `@RestControllerAdvice` convierte toda excepción en uno de estos dos cuerpos:

```json
{ "detail": "Usuario o contraseña incorrectos." }
{ "detail": { "code": "limite_trabajadores", "message": "Tu plan permite 5 trabajadores activos." } }
```

El `message` se muestra tal cual al usuario: va en español y en el tono de la app. Para errores de `@Valid`, junta el primer error en un texto ("El RUC tiene 11 dígitos."), porque el frontend no lee una lista de campos.

| HTTP | Cuándo | `code` de negocio |
| --- | --- | --- |
| 401 | Sin token, token vencido o refresh inválido | — |
| 403 | Rol sin permiso, negocio sin acceso, usuario desactivado | `cuenta_suspendida`, `suscripcion_vencida`, `usuario_inactivo` |
| 404 | No existe o es de otro negocio (nunca 403, para no revelar que existe) | — |
| 409 | Choca con una regla | `limite_trabajadores`, `usuario_duplicado`, `ruc_duplicado` |
| 422 | Datos inválidos | — |
| 429 | Demasiados intentos (validar código, login, recuperación) | `demasiados_intentos` |
| 500 | Error inesperado: se registra y se responde un texto genérico | — |

Hoy el frontend no tiene el 429 en su tabla de códigos. Lo trata como "desconocido", pero igual muestra el `message`.

**CORS:** solo si el frontend y el API están en dominios distintos. Permite los orígenes de `mipaguito.cors.origenes` con `allowCredentials=true`, que la cookie del refresh necesita.

## Endpoints

Son 43 rutas: 38 ya las consume el frontend (salen del simulador) y 5 son nuevas: refresh, ingesta y las tres de dispositivos. Las nuevas están marcadas con **Nuevo**. Las rutas fijas (`/negocios/mio`, `/validaciones/hoy`) se declaran antes que las de `{id}`.

### Autenticación

| Método y ruta | Rol | Cuerpo | Respuesta |
| --- | --- | --- | --- |
| `POST /auth/login` | Público | `usuario`, `contrasena` | `200` `{access_token, token_type:"bearer", expira_en, usuario}` + cookie `mp_refresh` |
| `POST /auth/refresh` **Nuevo** | Cookie | — | `200` igual que login, con cookie rotada |
| `GET /auth/me` | Todos | — | `Usuario` |
| `POST /auth/logout` | Todos | — | `204`, revoca el refresh y borra la cookie |
| `POST /auth/cambiar-contrasena` | Todos | `actual`, `nueva` | `204` · `422` si la actual no coincide |
| `POST /auth/recuperacion/solicitar` | Público | `identificador` | `200` `{destino}`, igual exista o no la cuenta |
| `POST /auth/recuperacion/verificar` | Público | `identificador`, `codigo` | `200` `{token_recuperacion}` (JWT de 10 min, solo para restablecer) |
| `POST /auth/recuperacion/restablecer` | Público | `token_recuperacion`, `nueva` | `204` y revoca todas las sesiones |

`Usuario`:

```json
{ "id": "…", "nombre": "Kevin Huamán Ríos", "rol": "trabajador", "identificador": "kevin.huaman",
  "negocio": { "id": "…", "nombre": "Bodega Doña Rosa", "acceso": "activo", "suscripcion_vence_el": "2026-11-10T05:00:00.000Z" } }
```

El `negocio` es `null` para el admin. El login de un trabajador desactivado responde `403` con `usuario_inactivo`.

### Validación de pagos (trabajador)

| Método y ruta | Cuerpo | Respuesta |
| --- | --- | --- |
| `POST /validaciones` | `codigo_seguridad`, `pago_id` (o `null`) | `ResultadoValidacion` |
| `GET /validaciones/hoy` | — | `Validacion[]` propias de hoy, la más reciente primero |
| `GET /validaciones/{pago_id}` | — | `Validacion` (re-confirmar una) · `404` si no es suya o no es de hoy |

```json
// ResultadoValidacion: uno de estos cuatro
{ "resultado": "validado",     "validacion": Validacion }
{ "resultado": "ya_validado",  "validacion": Validacion }
{ "resultado": "varios",       "candidatos": [ { "pago_id", "monto", "nombre_pagador", "fecha" } ] }
{ "resultado": "no_encontrado" }

// Validacion
{ "pago_id": "…", "monto": 18.5, "nombre_pagador": "Carmen Quispe", "fecha": "…Z",
  "validado_por": "Kevin Huamán Ríos", "validado_el": "…Z", "propia": true }
```

Al trabajador nunca le llega el `codigo_seguridad`, ni pagos que no pidió, ni totales del negocio. El único total que ve es la suma de sus propias validaciones.

### Pagos (titular)

| Método y ruta | Parámetros | Respuesta |
| --- | --- | --- |
| `GET /pagos` | `desde`, `hasta` (ISO), `estado` (`pendiente`/`validado`), `q`, `limite` | `Pago[]`, el más reciente primero |
| `GET /pagos/{id}` | — | `Pago` · `404` si es de otro negocio |

```json
// Pago
{ "id": "…", "nombre_pagador": "Rosa Mamani", "codigo_seguridad": "482", "monto": 12.5, "fecha": "…Z",
  "validacion": { "validado_por": "Kevin Huamán Ríos", "validado_el": "…Z" } }   // o null
```

`q` busca por código de seguridad exacto, monto (`12.5` o `12.50`) o parte del nombre. El frontend consulta cada 10 segundos (`VITE_POLLING_PAGOS_MS`), así que `GET /pagos` debe ser rápido: usa el índice `(negocio_id, fecha)` y un `limite` por defecto de 500.

### Ingesta y dispositivos **Nuevo**

| Método y ruta | Rol | Cuerpo | Respuesta |
| --- | --- | --- | --- |
| `POST /ingesta/pagos` | Dispositivo (`X-Dispositivo-Token`) | `id_externo`, `nombre_pagador`, `codigo_seguridad`, `monto`, `fecha` | `201` `{id, duplicado:false}` · `200` `{id, duplicado:true}` |
| `GET /dispositivos` | Titular | — | `[{id, nombre, celular_enmascarado, activo, ultimo_uso}]` |
| `POST /dispositivos` | Titular | `nombre`, `celular_enmascarado`, `titular_cuenta` | `201` `{id, token}`; el token se muestra **una sola vez** |
| `DELETE /dispositivos/{id}` | Titular | — | `204`, el celular deja de poder enviar pagos |

### Negocios

| Método y ruta | Rol | Cuerpo | Respuesta |
| --- | --- | --- | --- |
| `GET /negocios` | Admin | — | `ResumenNegocio[]` |
| `GET /negocios/{id}` | Admin | — | `ResumenNegocio` |
| `POST /negocios` | Admin | `nombre, rubro, distrito, direccion, ruc, titular{nombre, telefono, email}, plan_id` | `201` `ResumenNegocio`; crea el usuario titular y la primera suscripción |
| `PUT /negocios/{id}` | Admin | Igual sin `plan_id` | `ResumenNegocio` |
| `PATCH /negocios/{id}/estado` | Admin | `activo` | `ResumenNegocio`; al desactivar revoca las sesiones del negocio |
| `GET /negocios/mio` | Titular | — | `MiNegocio` |
| `PUT /negocios/mio` | Titular | `nombre, rubro, distrito, direccion, ruc, telefono` | `MiNegocio` |

```json
// ResumenNegocio
{ "id", "nombre", "rubro", "distrito", "direccion", "ruc", "titular": { "nombre", "telefono", "email" },
  "activo": true, "creado_el": "…Z", "plan": { "id", "nombre", "precio", "max_trabajadores" },
  "ultima_suscripcion": { "inicio", "fin" }, "trabajadores_activos": 2 }

// MiNegocio: los datos base + la cuenta Yape del dispositivo activo (o null)
{ …, "cuenta_yape": { "celular_enmascarado": "*** *** 412", "titular_cuenta": "Rosa Mamani", "conectada": true } }
```

Al crear un titular, el backend genera una clave temporal y la envía por correo (`debe_cambiar_contrasena = true`). El simulador usa `titular123` fija, y eso no debe pasar a producción.

### Planes y suscripciones

| Método y ruta | Rol | Cuerpo / parámetros | Respuesta |
| --- | --- | --- | --- |
| `GET /planes` | Admin | — | `[{id, nombre, precio, max_trabajadores, duracion_dias, activo, descripcion, titulares_activos}]` |
| `POST /planes` | Admin | `nombre, precio, max_trabajadores, descripcion` | `201` Plan |
| `PUT /planes/{id}` | Admin | Igual | Plan |
| `PATCH /planes/{id}/estado` | Admin | `activo` | Plan |
| `GET /suscripciones?negocio_id=` | Admin | — | `Suscripcion[]` de ese negocio |
| `GET /suscripciones/por-negocio` | Admin | — | `[{negocio{id, nombre, titular, activo}, plan, ultima{inicio, fin}}]` |
| `POST /suscripciones` | Admin | `negocio_id`, `plan_id` | `201` Suscripcion · `409` si el negocio está desactivado |
| `GET /suscripciones/mias` | Titular | — | `Suscripcion[]` |

`Suscripcion` = `{id, negocio_id, plan{id, nombre, precio, max_trabajadores}, inicio, fin, monto, registrado_por}`, donde `registrado_por` es el nombre del admin. Al renovar, si la vigente aún no vence, la nueva empieza el día en que termina la anterior; si ya venció, empieza hoy. Dura `duracion_dias`.

### Trabajadores (titular)

| Método y ruta | Cuerpo | Respuesta |
| --- | --- | --- |
| `GET /trabajadores` | — | `{trabajadores:[{id, nombre, telefono, usuario, activo, ultimo_acceso}], cupo:{maximo, plan}}` |
| `POST /trabajadores` | `nombre, telefono, usuario, clave_temporal` | `201` Trabajador · `409` `limite_trabajadores` / `usuario_duplicado` |
| `PUT /trabajadores/{id}` | `nombre, telefono, usuario` | Trabajador |
| `PATCH /trabajadores/{id}/estado` | `activo` | Trabajador · `409` `limite_trabajadores` al reactivar sin cupo |

### Notificaciones (titular)

| Método y ruta | Respuesta |
| --- | --- |
| `GET /notificaciones` | `[{id, tipo, titulo, texto, fecha, leida, pago_id}]`, últimas 50 |
| `PATCH /notificaciones/{id}/leida` | `204` |
| `POST /notificaciones/leer-todas` | `204` |

### Admin: reportes, auditoría y configuración

| Método y ruta | Parámetros / cuerpo | Respuesta |
| --- | --- | --- |
| `GET /reportes/plataforma` | `meses` = 3 o 6 | `{indicadores, ingresos_por_mes, titulares_por_plan, titulares_por_rubro, planes}` |
| `GET /auditoria` | `limite` | `[{id, usuario, accion, detalle, fecha, tipo}]` |
| `GET /configuracion` | — | `{soporte{correo, whatsapp}, dias_aviso_vencimiento, dias_gracia, avisos{por_vencer, vencida, titular_nuevo}, administradores[{nombre, email, cargo}]}` |
| `PATCH /configuracion` | Cualquier subconjunto de `soporte`, `dias_aviso_vencimiento`, `avisos` | Configuración completa |

`indicadores` = `titulares_activos`, `titulares_nuevos_mes`, `titulares_nuevos_90_dias`, `suscripciones_vigentes`, `suscripciones_por_vencer`, `suscripciones_vencidas`, `ingreso_promedio_por_titular`, `tasa_renovacion` (%). Las listas para gráficos son `[{etiqueta, valor}]`; los meses van abreviados en español ("oct."). La lógica exacta está en `src/simulador/manejadores/panel.ts` del frontend.

## Ingesta de pagos desde el celular del dueño

El celular del dueño es un cliente más del API, pero no inicia sesión como usuario. Se autentica como **dispositivo** del negocio con un token largo que el titular genera una vez. Así, si alguien roba la contraseña de un trabajador, no puede inventar pagos.

**Vincular el celular (una sola vez).**

1. El titular entra a la app y crea un dispositivo (`POST /dispositivos`).
2. El backend genera 32 bytes aleatorios, guarda su SHA-256 en `dispositivos.token_hash` y devuelve el token en claro **solo en esa respuesta**.
3. La app del celular guarda el token en almacenamiento seguro (Android Keystore / EncryptedSharedPreferences). La forma más cómoda de pasarlo es un QR que muestra la web.
4. Si el celular se pierde, el titular lo elimina (`DELETE /dispositivos/{id}`) y el token deja de servir al instante.

**Enviar un pago.** Cada notificación de Yape que capta el celular se envía así:

```http
POST /api/ingesta/pagos
X-Dispositivo-Token: 8f3K…
Content-Type: application/json

{ "id_externo": "yape-2026-10-23T14:05:12-482-12.50", "nombre_pagador": "Rosa Mamani",
  "codigo_seguridad": "482", "monto": 12.50, "fecha": "2026-10-23T14:05:12.000Z" }
```

Qué hace el backend, todo en una transacción:

1. Busca el dispositivo por `SHA-256(token)`. Si no existe o está inactivo, responde `401`. Si el negocio no tiene acceso, `403`.
2. Valida los datos: `codigo_seguridad` de 3 dígitos, `monto` > 0 y `fecha` no más de 5 minutos en el futuro. `nombre_pagador` puede venir vacío y se guarda `NULL`.
3. Calcula `dia_local` = la fecha en America/Lima.
4. Inserta el pago. Si choca con `uq_pagos_externo`, el celular ya lo había mandado: responde `200` con el id existente y `duplicado: true`, sin crear otra notificación.
5. Crea la notificación `pago_nuevo` ("Pago nuevo: S/ 12.50" · "De Rosa Mamani · Código 482") y actualiza `dispositivos.ultimo_uso`.

La clave para no duplicar es `id_externo`. Si la notificación de Yape no trae un id propio, el celular arma uno estable con fecha, código y monto, como en el ejemplo. Con esto el celular puede reintentar sin miedo cuando no hay internet: debe guardar los pagos en una cola local y reenviarlos hasta recibir `200` o `201`.

El frontend no necesita WebSockets: el titular ya consulta pagos y notificaciones cada 10 segundos. Si más adelante quieres que llegue al instante, se puede agregar SSE (`GET /pagos/stream`) sin tocar este flujo.

## Validación de pagos

`POST /validaciones` es el endpoint más delicado: dos trabajadores pueden enviar el mismo código en el mismo segundo y solo uno debe ganar. La regla "una sola vez" la garantiza un `UPDATE` condicional, no la lectura previa.

```mermaid
flowchart TD
    A["El trabajador envía el código<br/>(y el pago_id si ya eligió uno)"] --> B["Busca pagos de hoy con ese código"]
    B -- ninguno --> NE["no_encontrado"]
    B --> D{"¿Qué encontró?"}
    D -- todos validados --> YV["ya_validado"]
    D -- varios pendientes --> V["varios: devuelve los candidatos<br/>y el trabajador elige"]
    V -- reenvía con pago_id --> A
    D -- uno pendiente o pago_id --> U["UPDATE … WHERE validado_por IS NULL"]
    U -- 1 fila --> OK["validado"]
    U -- "0 filas: otro trabajador ganó" --> YV
```

Si dos trabajadores validan el mismo pago a la vez, ambos llegan al UPDATE, pero solo uno cambia la fila. El otro recibe ya\_validado con el nombre de quien ganó.

Pasos del servicio (`@Transactional`):

1. Revisa que `codigo_seguridad` tenga 3 dígitos (si no, `422`) y descuenta un intento del límite (si se pasó, `429`).
2. Busca los pagos de hoy con ese código:

```sql
SELECT * FROM pagos
WHERE negocio_id = :negocio AND dia_local = :hoyLima AND codigo_seguridad = :codigo
ORDER BY fecha DESC;
```

3. Decide según lo que encontró:
   - **Ninguno** (o `pago_id` no está entre ellos): `no_encontrado`.
   - **Llegó `pago_id`**: intenta validar ese.
   - **Un solo pendiente**: intenta validar ese.
   - **Varios pendientes**: `varios` con los candidatos (monto, nombre y hora, sin código). El trabajador elige y reenvía con `pago_id`.
   - **Ninguno pendiente**: `ya_validado` con el más reciente.
4. Para validar, ejecuta:

```sql
UPDATE pagos SET validado_por = :trabajador, validado_el = :ahora
WHERE id = :pagoId AND negocio_id = :negocio AND validado_por IS NULL;
```

5. Si afectó 1 fila, responde `validado`. Si afectó 0, otro trabajador ganó la carrera: relee el pago y responde `ya_validado` con su nombre. `propia` es `true` cuando `validado_por` es quien pregunta.

En Spring Data JPA, el paso 4 es un `@Modifying @Query` que devuelve `int`. No uses `save()` de la entidad para esto: con `save()`, dos peticiones a la vez pueden leer "pendiente" y ambas escribir.

**Mis validaciones de hoy.** `GET /validaciones/hoy` filtra `validado_por = yo AND dia_local = hoy` con el índice `ix_pagos_validador_dia`. `GET /validaciones/{pago_id}` devuelve una sola con el mismo filtro y es la que usa el botón "Confirmar" de cada fila.

**Cierre de caja.** Lo resuelve la app con estos dos endpoints: suma la lista de `GET /validaciones/hoy` y re-confirma cada pago con `GET /validaciones/{pago_id}`. El backend no guarda cierres ni necesita una tabla para eso.

## Seguridad, límites y tareas programadas

Un código de 3 dígitos solo tiene 1 000 combinaciones. El límite de intentos es lo que impide que un trabajador pruebe códigos al azar para descubrir pagos y ventas.

| Límite | Valor sugerido | Respuesta al pasarse |
| --- | --- | --- |
| `POST /validaciones` por trabajador | 10 por minuto y 5 `no_encontrado` seguidos (luego 2 minutos de espera) | `429` `demasiados_intentos` |
| `POST /auth/login` por identificador + IP | 5 por 15 minutos | `429` |
| `POST /auth/recuperacion/*` | 3 códigos por hora y 5 intentos por código | `429` / `422` |
| `POST /ingesta/pagos` por dispositivo | 60 por minuto | `429` |

Con una sola instancia del backend, Bucket4j en memoria alcanza. Si luego corres varias instancias, mueve los contadores a Redis.

Otras reglas de seguridad:

- **Auditoría de validaciones fallidas:** registra los `no_encontrado` por trabajador. Muchos seguidos son una señal que el titular debería ver.
- **Aislamiento por negocio:** todas las consultas llevan `negocio_id` del token. Prueba esto con un test de integración por endpoint: el titular A pide un pago del negocio B y recibe `404`.
- **Secretos:** la clave JWT, la clave de MySQL y la del correo van en variables de entorno.
- **HTTPS obligatorio en producción:** la cookie del refresh es `Secure`.
- **Logs:** nunca registres contraseñas, tokens ni el cuerpo completo de `/auth/*`.

Tareas programadas (`@Scheduled`, zona America/Lima):

| Cuándo | Tarea |
| --- | --- |
| Diario 08:00 | Notificación `suscripcion` a los negocios que vencen en `dias_aviso_vencimiento` días (si `aviso_por_vencer`) y a los vencidos ayer (si `aviso_vencida`) |
| Diario 03:00 | Borrar refresh tokens vencidos hace 7 días o más y códigos de recuperación usados o vencidos |
| Cada 10 min | Avisar al titular si su celular lleva 24 h sin enviar nada en horario de atención (opcional; no lo desactiva) |

## Cambios en el frontend y orden de trabajo

El frontend ya habla este contrato, así que solo necesita dos cambios. Puedo hacerlos cuando el backend tenga login y refresh.

- [ ] **Refresh token:** que el interceptor de `clienteHttp` llame a `POST /auth/refresh` (con `withCredentials: true`) al recibir un `401` y reintente la petición una vez. Si el refresh falla, cierra la sesión. El token de acceso pasa de `localStorage` a memoria.
- [ ] **Dispositivos:** una pantalla en el perfil del titular para vincular el celular (con QR) y desvincularlo. Agregar también el `429` a la tabla de errores.

Orden sugerido para el backend. Cada paso se puede probar con el frontend apuntando a Spring (`VITE_USE_MOCKS=false`, `VITE_API_PROXY=http://localhost:8080`):

1. Proyecto base: Flyway con el esquema, Jackson snake\_case, manejador de errores `{detail}` y CORS.
2. Autenticación: login, `/auth/me`, logout, refresh y el filtro JWT con el acceso del negocio. Con esto ya entran los tres roles.
3. Admin: planes, negocios, suscripciones, auditoría y configuración.
4. Titular: mi negocio, trabajadores con el límite del plan, y dispositivos.
5. Ingesta de pagos y notificaciones. Mientras la app del celular no exista, prueba con `curl` o Postman.
6. Pagos del titular y validación del trabajador, con su test de concurrencia (dos hilos validando el mismo código).
7. Reportes, recuperación de contraseña por correo y tareas programadas.

La referencia de comportamiento es el simulador del frontend (`src/simulador/manejadores/`). Si el backend responde lo mismo que el simulador, las pantallas funcionan sin cambios.
