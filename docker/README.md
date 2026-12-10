# Docker — epam-nequi-technical-test

Guía breve para levantar el stack (app Spring Boot + PostgreSQL 16) con Docker Compose.

## 1. Requisitos

- Docker Engine con **Compose v2** (`docker compose`, sin guion). Verificar con `docker compose version`.
- Para construir la imagen, el build necesita los fuentes del proyecto (`pom.xml`, `src/`, `mvnw`, `.mvn/`), por eso el contexto de build es la raíz.

## 2. Cómo levantar todo

**Ejecutar siempre desde la raíz del proyecto:**

```bash
docker compose -f docker/docker-compose.yml up --build
```

¿Por qué desde la raíz? El compose define `build.context: ..` (es decir, la raíz del proyecto) con `dockerfile: docker/Dockerfile`. La aplicación se compila **dentro** de la imagen (etapa `builder` con Maven wrapper), así que el contexto debe contener el proyecto completo. La app queda disponible en `http://localhost:8080` (salvo cambio de `APP_PORT`).

## 3. Servicios y topología de red

| Servicio | Imagen / build | Red | Publicación |
|---|---|---|---|
| `app` | Construida desde `docker/Dockerfile` (contexto raíz) | `backend` (internal) | `${APP_PORT:-8080}:8080` |
| `db` | `postgres:16-alpine` | `backend` (internal) | **ninguna** |

- **`backend`**: única red del stack, con `internal: true`; transporta todo el tráfico app ↔ db (la app se conecta a la BD en `db:5432`). Al ser interna, no hay salida ni entrada de red desde containers hacia el exterior.
- **El acceso del host a la app es solo por el puerto publicado** `8080`: la publicación de puertos es independiente de la red — Docker publica `${APP_PORT:-8080}:8080` contra el contenedor aunque la única red sea interna. `internal: true` únicamente bloquea la conectividad externa de los containers dentro de esa red; no impide que el puerto publicado del host funcione.
- **La BD no publica puertos a propósito** (no tiene sección `ports:`), por lo que **no es accesible desde el host**. Para verificarlo:

```bash
docker compose -f docker/docker-compose.yml ps
# En la fila del servicio `db`, la columna de puertos debe aparecer vacía (sin mappings).
```

Además, `app` espera a que `db` pase su healthcheck (`pg_isready`) antes de arrancar (`depends_on: condition: service_healthy`).

## 4. Variables de entorno

Copiar el ejemplo y ajustarlo si hace falta:

```bash
cp docker/.env.example docker/.env
```

| Variable | Default | Uso |
|---|---|---|
| `DB_NAME` | `franquicias` | Nombre de la BD (Postgres y R2DBC) |
| `DB_USER` | `postgres` | Usuario de la BD |
| `DB_PASSWORD` | `postgres` | Contraseña de la BD |
| `APP_PORT` | `8080` | Puerto publicado en el host para la app |

Estos nombres coinciden con los placeholders que lee `src/main/resources/application.yaml` (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`); `DB_HOST` y `DB_PORT` los fija el compose (`db` / `5432`) y no son del `.env`.

## 5. Inicialización de la BD

La base de datos es **efímera por diseño** (prueba técnica, sin necesidad de persistencia): no existe volumen con nombre, el directorio de datos vive dentro del contenedor. Por eso, el script `docker/postgres/conf/init-postgresql.sql` (esquema de referencia), montado en `/docker-entrypoint-initdb.d/01-init-postgresql.sql`, se aplica en **cada** arranque del contenedor `db`: cada `docker compose up` (o recreación del contenedor) deja la BD vacía y vuelve a ejecutar el script. No hace falta ningún comando extra para re-ejecutarlo.

## 6. Comandos útiles

```bash
# Logs
docker compose -f docker/docker-compose.yml logs -f app
docker compose -f docker/docker-compose.yml logs -f db

# Shell psql dentro de la BD (desde el host, vía el contenedor)
docker compose -f docker/docker-compose.yml exec db psql -U postgres -d franquicias

# Detener y borrar contenedores (no hay volumen: los datos se pierden al recrear el contenedor)
docker compose -f docker/docker-compose.yml down
```

En el siguiente `up` la BD arranca de nuevo vacía y el script de inicialización se aplica otra vez; `down -v` no es necesario para eso.

Si cambiaste `DB_USER`/`DB_NAME` en `.env`, usa esos valores en el comando `psql`.

## 7. Limitaciones conocidas

- **La imagen no se construyó ni ejecutó en el entorno de desarrollo** (no hay Docker disponible allí). Los artefactos de despliegue se validaron por revisión y por compilación local del jar; la ejecución del stack queda pendiente de verificación.
- **No hay HEALTHCHECK en el contenedor `app`**: la app no expone endpoint de actuator y la imagen JRE no trae `curl`/`wget` (documentado en `docker/Dockerfile`). Solo `db` tiene healthcheck.
- **La BD no persiste datos**: no hay volumen para `/var/lib/postgresql/data`; al recrear el contenedor, todos los datos insertados se pierden y el esquema se reinicia (ver §5).