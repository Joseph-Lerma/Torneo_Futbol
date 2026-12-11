# Torneo de fútbol aficionado

Sistema para gestionar un torneo de fútbol aficionado: equipos, jugadores,
calendario, resultados y tabla de posiciones.
Proyecto de Desarrollo de Software III · Universidad del Valle · Equipo Visca Barça.

## Integrantes

- Jorman Alexis Botero Gaviria
- Daniel Hernández Ramírez
- Jhon Sebastián Londoño González
- Juan David Agudelo Calvo
- Joseph Gabriel Lerma Delgado

## Qué hace

| Pieza | Tecnología | Qué hace |
|---|---|---|
| `torneo-service` | Spring Boot 4 · Java 21 · PostgreSQL | Equipos (con escudo) y jugadores (con foto), habilitación con 7 jugadores, calendario todos contra todos, programación, registro y corrección de resultados con sus anotadores. Al guardar un resultado publica `PartidoFinalizado` en RabbitMQ. Al consultar un equipo pide su posición a `estadisticas-service` por HTTP. |
| `estadisticas-service` | Spring Boot 4 · Java 21 · PostgreSQL | Consume `PartidoFinalizado` una sola vez por partido y versión, y mantiene guardadas la tabla de posiciones y la de goleadores. Tiene además la tabla de contraste que recalcula en cada consulta, solo para la medición de desempeño. |
| `frontend` | Angular 22 · señales · pnpm | Vista pública (tabla, goleadores y calendario con filtros) y vista de administración (inscripción, calendario, programación y resultados) con inicio de sesión en Keycloak. Diseño propio y responsivo, con las tipografías instaladas en el proyecto. |
| RabbitMQ | Corredor de mensajes | Lleva `PartidoFinalizado` de un servicio al otro por el exchange `torneo.eventos`. |
| Keycloak | Identidad | Realm `torneo` (exportado en `infra/keycloak/realm.json`) con los roles `organizador` y `delegado`. Los dos servicios validan el token y aplican la matriz de autorización. Al inscribir un equipo, torneo-service crea la cuenta del delegado con la cuenta de servicio `torneo-service` (solo `manage-users` y `view-realm`). |
| MinIO | Almacenamiento compatible con S3 | Guarda escudos y fotografías; en la base solo queda la clave del objeto. |

Cada servicio tiene su propia base de datos; ninguno lee las tablas del otro.

### Principales endpoints

| Servicio | Método y ruta | Quién |
|---|---|---|
| torneo | `GET /api/equipos`, `GET /api/equipos/{id}` (con posición y puntos), `GET /api/equipos/{id}/jugadores`, `GET /api/partidos?jornada=&equipoId=&estado=&page=&size=` | público |
| torneo | `POST /api/equipos`, `POST /api/calendario/generar`, `PUT /api/partidos/{id}/programacion`, `POST` y `PUT /api/partidos/{id}/resultado` | organizador |
| torneo | `POST /api/equipos/{id}/jugadores`, `POST /api/equipos/{id}/escudo`, `POST /api/jugadores/{id}/foto` | organizador, o delegado en su propio equipo |
| estadísticas | `GET /api/tabla`, `GET /api/tabla/{equipoId}`, `GET /api/goleadores`, `GET /api/tabla/contraste` | público |

## Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| `torneo-service/` | Servicio Spring Boot de torneo |
| `estadisticas-service/` | Servicio Spring Boot de estadísticas |
| `frontend/` | Cliente Angular |
| `infra/` | `compose.yaml`, realm de Keycloak (`infra/keycloak/realm.json`) y los guiones de siembra y medición (`*.ps1`, `carga/tabla.js`) |
| `docs/` | Bitácora de decisiones (`docs/bitacora.md`) y mediciones (`docs/mediciones/`) |
| `.github/workflows/` | Pipeline de integración continua |

## Requisitos previos

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (o Docker Engine con Docker Compose v2).
- Git.
- Para el frontend: Node 22 o superior y pnpm 11 (`npm install -g pnpm@11`).
- Windows con PowerShell. Todos los comandos de este README se escriben en PowerShell, por ejemplo
  en la terminal integrada de IntelliJ IDEA (*View → Tool Windows → Terminal*), que abre en la raíz
  del repositorio.
- Para ejecutar las pruebas de los servicios: Java 21. Maven no hace falta, cada servicio trae su `mvnw`.

Los puertos 8080, 8081, 8082, 9000, 9001 y 15672 deben estar libres.

## Levantar el sistema

Desde la raíz del repositorio:

```powershell
cd infra
docker compose up -d --build
cd ..
```

La primera vez tarda varios minutos, porque descarga las imágenes y compila los dos servicios.
Para ver el estado: `docker compose ps`. Para apagar todo: `docker compose down`
(agrega `-v` para borrar también los datos).

### Puertos

| Servicio | Dirección | Credenciales |
|---|---|---|
| torneo-service | http://localhost:8081 | — |
| estadisticas-service | http://localhost:8082 | — |
| Keycloak (consola) | http://localhost:8080 | `admin` / `admin` |
| RabbitMQ (consola) | http://localhost:15672 | `guest` / `guest` |
| MinIO (API) | http://localhost:9000 | — |
| MinIO (consola) | http://localhost:9001 | `minio` / `minio12345` |

### Usuarios de prueba (realm `torneo`)

| Usuario | Contraseña | Rol | Equipo |
|---|---|---|---|
| `organizador` | `organizador` | organizador | — |
| `delegado` | `delegado` | delegado | `equipo_id = 1` |

Los delegados de los equipos nuevos no se agregan aquí: al inscribir el equipo con el correo del
delegado, torneo-service crea su cuenta en Keycloak y la pantalla muestra una sola vez la contraseña
temporal, que Keycloak pide cambiar en el primer ingreso. Esas cuentas viven en el Keycloak de
`start-dev`: se conservan al detener y arrancar el compose, pero no con `docker compose down`.

El realm se importa solo al arrancar Keycloak. Para obtener un token de prueba:

```powershell
(Invoke-RestMethod -Method Post -Uri http://localhost:8080/realms/torneo/protocol/openid-connect/token `
  -Body @{ grant_type = 'password'; client_id = 'torneo-frontend'; username = 'delegado'; password = 'delegado' }).access_token
```

### Comprobar que los servicios se comunican

Con todo levantado, desde la raíz del repositorio:

```powershell
cd infra
powershell -ExecutionPolicy Bypass -File .\verificar-evento.ps1
cd ..
```

Registra un resultado 2-1 con el usuario `organizador` y mide cuánto tarda la tabla de
`estadisticas-service` en cambiar (la meta es menos de 5 s). Necesita la base vacía o con
partidos sin resultado; si ya no quedan, reinicia con `docker compose down -v`.

## Frontend

El frontend se ejecuta aparte del compose:

Desde la raíz del repositorio, en otra pestaña de la terminal (el servidor queda corriendo):

```powershell
cd frontend
pnpm install
pnpm start
```

Abre http://localhost:4200. Sin iniciar sesión se ven la tabla, los goleadores y el calendario.
Con **Iniciar sesión** (usuario `organizador` o `delegado`) aparecen **Inscripción** y, para el
organizador, **Partidos**:

| Rol | Inscripción | Partidos |
|---|---|---|
| organizador | Pestañas **Equipos** (nombre, usuario y correo del delegado, escudo; se le crea la cuenta en Keycloak y se muestra su contraseña temporal una vez) y **Jugadores** de cualquier equipo | Generar el calendario, programar un partido y registrar su resultado con los goles de cada jugador |
| delegado | Solo **Jugadores**, en su propio equipo | — |

La interfaz solo muestra u oculta: quien autoriza es cada servicio. Si un servicio rechaza una
operación, el formulario muestra el mensaje que devuelve.

Si la página queda en blanco, revisa que Keycloak esté arriba (`docker compose ps`).

## Recorrido completo desde cero

Desde la raíz del repositorio:

```powershell
cd infra
docker compose down -v          # base limpia
docker compose up -d --build
# espera un minuto a que Keycloak y los servicios terminen de arrancar
powershell -ExecutionPolicy Bypass -File .\sembrar-torneo.ps1   # 20 equipos y 190 partidos finalizados
cd ..
```

Después, en http://localhost:4200 la tabla muestra los 20 equipos. La siembra deja el
calendario generado; para probar programar y registrar desde la interfaz, empieza otra vez
desde `docker compose down -v` e inscribe los equipos a mano.

## Mediciones

Las tres mediciones de calidad están en [`docs/mediciones/`](docs/mediciones/README.md), con el
procedimiento para repetir cada una.

## Pruebas

Desde la raíz del repositorio, con Docker Desktop abierto (las pruebas de integración usan
Testcontainers):

```powershell
# Servicios: verify corre las pruebas y genera la cobertura en target\site\jacoco\index.html
cd torneo-service
.\mvnw.cmd verify
cd ..\estadisticas-service
.\mvnw.cmd verify
cd ..

# Frontend
cd frontend
pnpm test --watch=false
cd ..
```

La construcción falla si la cobertura de instrucciones de la capa de dominio baja del 70 %.
En Linux o macOS se usa `./mvnw verify` en lugar de `.\mvnw.cmd verify`.

Si las pruebas de integración fallan con `Could not find a valid Docker environment`, abre Docker
Desktop y espera a que diga *Engine running*. Si ya estaba abierto, algunas versiones de Docker
Desktop necesitan fijar la versión de su API para Testcontainers, una sola vez por usuario:

```powershell
Set-Content "$env:USERPROFILE\.docker-java.properties" "api.version=1.44"
```

## Integración continua

Cada push y cada pull request ejecuta `.github/workflows/ci.yml`: compila y prueba los dos
servicios y el frontend. Las ramas `develop` y `main` exigen que el check **CI OK** esté en verde
y dos aprobaciones para fusionar.

Ejecución verde sobre `main`: [ejecución 240 del CI](https://github.com/Joseph-Lerma/Torneo_Futbol/actions/runs/48847184373) (commit `79a409e`, con el que se desplegó en AWS).

## Flujo de trabajo

1. Crear la rama desde `develop` con la clave de Jira: `SCRUM-<número>-<descripcion-corta>`.
2. Hacer commits que empiecen con la clave: `SCRUM-<número>: <qué hace>`.
3. Abrir el pull request hacia `develop` y pedir revisión.
4. Fusionar cuando tenga dos aprobaciones y el CI en verde.

## Documentación

- [Bitácora de decisiones](docs/bitacora.md)
- [Mediciones de RQ-01, RQ-02 y RQ-03](docs/mediciones/README.md)
- [Despliegue en AWS con Kubernetes (k3s)](docs/DESPLIEGUE-AWS.md)
