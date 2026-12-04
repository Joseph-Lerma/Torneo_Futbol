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

## Estado actual

El proyecto está en construcción. Esto es lo que ya funciona:

| Pieza | Tecnología | Qué hace hoy |
|---|---|---|
| `torneo-service` | Spring Boot 4 · Java 21 · PostgreSQL | Publica el evento `PartidoFinalizado` en RabbitMQ (desde un endpoint de prueba) y tiene el manejador global de errores y la validación de entrada. |
| `estadisticas-service` | Spring Boot 4 · Java 21 · PostgreSQL | Recibe `PartidoFinalizado` desde RabbitMQ y lo registra en el log. Incluye el cálculo de la tabla de posiciones con sus criterios de desempate y el manejador global de errores. |
| `frontend` | Angular 22 · pnpm | Esqueleto con las rutas `/tablas` y `/calendario`. |
| RabbitMQ | Corredor de mensajes | Lleva `PartidoFinalizado` de un servicio al otro. |
| Keycloak | Identidad | Realm `torneo` con los roles `organizador` y `delegado` y un usuario de prueba por rol. |
| MinIO | Almacenamiento compatible con S3 | Bucket `torneo`, listo para los escudos y las fotografías. |

Cada servicio tiene su propia base de datos; ninguno lee las tablas del otro.

## Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| `torneo-service/` | Servicio Spring Boot de torneo |
| `estadisticas-service/` | Servicio Spring Boot de estadísticas |
| `frontend/` | Cliente Angular |
| `infra/` | `compose.yaml` y realm de Keycloak (`infra/keycloak/realm.json`) |
| `docs/` | Bitácora de decisiones (`docs/bitacora.md`) |
| `.github/workflows/` | Pipeline de integración continua |

## Requisitos previos

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (o Docker Engine con Docker Compose v2).
- Git.
- Para el frontend: Node 22 o superior y pnpm 11 (`npm install -g pnpm@11`).
- Para ejecutar las pruebas de los servicios: Java 21. Maven no hace falta, cada servicio trae su `mvnw`.

Los puertos 8080, 8081, 8082, 9000, 9001 y 15672 deben estar libres.

## Levantar el sistema

Desde la raíz del repositorio:

```bash
cd infra
docker compose up -d --build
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

El realm se importa solo al arrancar Keycloak. Para obtener un token de prueba:

```bash
curl -X POST http://localhost:8080/realms/torneo/protocol/openid-connect/token \
  -d grant_type=password -d client_id=torneo-frontend \
  -d username=delegado -d password=delegado
```

### Comprobar que los servicios se comunican

Con todo levantado, desde `infra/` en PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\verificar-evento.ps1
```

Registra un resultado 2-1 con el usuario `organizador` y mide cuánto tarda la tabla de
`estadisticas-service` en cambiar (la meta es menos de 5 s). Necesita la base vacía o con
partidos sin resultado; si ya no quedan, reinicia con `docker compose down -v`.

## Frontend

El frontend se ejecuta aparte del compose:

```bash
cd frontend
pnpm install
pnpm start
```

Abre http://localhost:4200.

## Pruebas

Desde la raíz del repositorio:

```bash
# Servicios (las pruebas de integración usan Testcontainers: Docker debe estar corriendo)
(cd torneo-service && ./mvnw test)
(cd estadisticas-service && ./mvnw test)

# Frontend
(cd frontend && pnpm test --watch=false)
```

En Windows (PowerShell) usa `.\mvnw.cmd test` en lugar de `./mvnw test`.

## Integración continua

Cada push y cada pull request ejecuta `.github/workflows/ci.yml`: compila y prueba los dos
servicios y el frontend. Las ramas `develop` y `main` exigen que el check **CI OK** esté en verde
y dos aprobaciones para fusionar.

## Flujo de trabajo

1. Crear la rama desde `develop` con la clave de Jira: `SCRUM-<número>-<descripcion-corta>`.
2. Hacer commits que empiecen con la clave: `SCRUM-<número>: <qué hace>`.
3. Abrir el pull request hacia `develop` y pedir revisión.
4. Fusionar cuando tenga dos aprobaciones y el CI en verde.

## Documentación

- [Bitácora de decisiones](docs/bitacora.md)
