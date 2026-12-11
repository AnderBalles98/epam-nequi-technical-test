# Franchises API (EPAM/Nequi Technical Test)

REST API for managing **franchises**, their **branches** and the **products** in each branch, including stock management and a per-franchise report of the highest-stock product of each branch. Built with Spring Boot (WebFlux + R2DBC over PostgreSQL) and Java 21. The full contract is documented in [`openapi.yaml`](openapi.yaml) (OpenAPI 3.0.3, served conceptually at `http://localhost:8080`).

## Requirements

- **Docker Engine** with **Compose v2** (`docker compose`, no hyphen). Verify with:

  ```bash
  docker compose version
  ```

## Build the image

Run from the **project root**:

```bash
docker build -f docker/Dockerfile -t epam-nequi-technical-test:local .
```

The build context must be the project root, not `docker/`: the multi-stage `docker/Dockerfile` compiles the application **inside** the image (`eclipse-temurin:21-jdk` builder that runs `./mvnw dependency:go-offline` and then `./mvnw clean package -DskipTests`), so the context has to contain `pom.xml`, `src/`, `mvnw`, `mvnw.cmd` and `.mvn/`. The resulting runtime image (`eclipse-temurin:21-jre`, non-root user) contains only the executable jar at `/app/app.jar`, exposes port `8080`, and accepts JVM tuning through the `JAVA_OPTS` environment variable.

## Run the stack

Optionally configure environment variables (defaults work as-is):

```bash
cp docker/.env.example docker/.env
```

Available variables in `docker/.env.example`: `DB_NAME` (default `franquicias`), `DB_USER` (default `postgres`), `DB_PASSWORD` (default `postgres`), `APP_PORT` (default `8080`).

Then, **from the project root**, bring everything up:

```bash
docker compose -f docker/docker-compose.yml up --build
```

What happens:

1. The Compose project defines two services, `app` and `db`, on a single network `backend`.
2. The `db` service (`postgres:16-alpine`) initialises itself by running `docker/postgres/conf/init-postgresql.sql`, bind-mounted read-only into the container at `/docker-entrypoint-initdb.d/01-init-postgresql.sql`, and publishes a healthcheck based on `pg_isready`.
3. The `app` service waits for the database to pass that healthcheck (`depends_on: db: condition: service_healthy`) before starting.
4. The app then listens on **`http://localhost:8080`** (or on the port you set via `APP_PORT`).

## Network topology

| Service | Image / build | Network | Published ports |
|---|---|---|---|
| `app` | Built from `docker/Dockerfile` (project-root context) | `backend` (internal) | `${APP_PORT:-8080}:8080` |
| `db` | `postgres:16-alpine` | `backend` only | **none** |

- `backend` is the only network of the stack and is declared `internal: true`: containers on it can reach each other (the app connects to the DB at `db:5432`), but the network has no gateway to the outside.
- The **db has no `ports:` mapping on purpose**, so PostgreSQL is unreachable from the host. Only the app is reachable, through its published port.
- Verify with:

  ```bash
  docker compose -f docker/docker-compose.yml ps
  # The `db` row must show an empty PORTS column (no mappings).
  ```

## Database lifecycle

The database is **ephemeral by design**: this is a technical test and persistence is not required, so there is **no named volume** — the data directory lives inside the container. Consequences:

- The DDL script `docker/postgres/conf/init-postgresql.sql` is re-applied on **every** `db` container start, and the database starts empty each time.
- All data is **lost when the container is recreated** (including `docker compose down`; no extra cleanup step is needed).

## Useful commands

Run all of these from the project root:

```bash
# Stream logs
docker compose -f docker/docker-compose.yml logs -f app
docker compose -f docker/docker-compose.yml logs -f db

# Open a psql shell inside the db container (adjust -U/-d if you changed .env)
docker compose -f docker/docker-compose.yml exec db psql -U postgres -d franquicias

# Stop and remove the containers
docker compose -f docker/docker-compose.yml down

# Rebuild the image and start again
docker compose -f docker/docker-compose.yml up --build
```

## Health and metrics

The application publishes a deliberately restricted Actuator surface: only **`GET /actuator/health`** and **`GET /actuator/info`** are exposed over HTTP (`management.endpoints.web.exposure.include: health,info` in `src/main/resources/application.yaml`). Every other actuator endpoint (`env`, `beans`, `metrics`, ...) is disabled and answers `404`.

| Endpoint | What it returns | Example |
|---|---|---|
| `GET /actuator/health` | Aggregate application health as `{"status":"UP"}` when healthy (non-2xx otherwise) | `curl -s http://localhost:8080/actuator/health` → `{"status":"UP"}` |
| `GET /actuator/info` | Application info (only the build info is included; environment details are disabled with `management.info.env.enabled: false`) | `curl -s http://localhost:8080/actuator/info` |

Health **details are not exposed** (`management.endpoint.health.show-details: never`): the endpoint reports only the aggregate status, never component-level information such as the database connection.

The runtime image defines a container `HEALTHCHECK` that probes that endpoint from inside the container:

```dockerfile
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD curl -fsS http://localhost:8080/actuator/health || exit 1
```

`docker/docker-compose.yml` declares no compose-level healthcheck for the `app` service, so it **inherits the image-defined check** — `docker compose -f docker/docker-compose.yml ps` shows the app's status (`starting` during the 40s start period, then `healthy`/`unhealthy`). After 3 consecutive failed probes (30s apart, 5s timeout each) the container is marked `unhealthy`.

## Limitations

- The health endpoint exposes no details: `management.endpoint.health.show-details: never`, so `/actuator/health` never reveals component-level information (see [Health and metrics](#health-and-metrics)).
- The database does not persist data across container recreation (see [Database lifecycle](#database-lifecycle)).

## Local deployment

To run the service without Docker: a local PostgreSQL, the schema script applied manually, and the app started with the Maven wrapper.

### Prerequisites

| Tool | Version | Install |
|---|---|---|
| JDK | 21 recommended; Java 17+ supported by the build configuration | Linux: `sudo apt install openjdk-21-jdk` (Debian/Ubuntu) or `sudo dnf install java-21-openjdk-devel` (Fedora/RHEL). macOS: `brew install openjdk@21`. Windows: install from [adoptium.net](https://adoptium.net/) or your package manager (`winget install EclipseAdoptium.Temurin.21.JDK`), and make sure `java` is on your `PATH`. |
| Maven | not required | The Maven wrapper (`./mvnw`, which bootstraps Maven 3.10.2) is included in the repository; it only needs a JDK to run. If you prefer, install Maven 3.9+ and use `mvn` instead of `./mvnw`. |
| PostgreSQL | 16 | Linux: `sudo apt install postgresql-16` then `sudo systemctl start postgresql`. macOS: `brew install postgresql@16` then `brew services start postgresql@16`. Windows: install from [postgresql.org/download/windows](https://postgresql.org/download/windows). Verify with `psql --version`. |

> The wrapper needs a JDK on the machine to bootstrap itself, and the project runs on JDK 21 in practice; `pom.xml` declares Java 17 as the compile target, so any JDK 17+ works for the build.

### Create the database and user

The application connects to database **`nequi`** with user **`postgres`** and password **`0000`** by default (these are the defaults declared in `src/main/resources/application.yaml`). Create them with a superuser account — on a typical local install the `postgres` role already exists:

```bash
psql -U postgres -c "CREATE DATABASE nequi;"
```

If your local PostgreSQL setup uses different credentials, either adapt the app through the environment variables in the next step, or create a matching role:

```bash
psql -U postgres -c "ALTER USER postgres PASSWORD '0000';"
```

Then apply the schema of record — the application **does not** create any schema at startup (`spring.sql.init.mode: never`), so the DDL script must be applied manually:

```bash
psql -h localhost -U postgres -d nequi -f docker/postgres/conf/init-postgresql.sql
```

The DDL is idempotent: it drops and recreates the tables (`DROP TABLE IF EXISTS ... CASCADE` before each `CREATE TABLE`), so it is safe to re-run — but re-running it **wipes existing data**.

### Environment variables

The app reads five environment variables (every one with a localhost-friendly default in `application.yaml`):

| Variable | Default | Meaning |
|---|---|---|
| `DB_HOST` | `localhost` | Hostname of the PostgreSQL server |
| `DB_PORT` | `5432` | Port of the PostgreSQL server |
| `DB_NAME` | `nequi` | Database name |
| `DB_USER` | `postgres` | Database user |
| `DB_PASSWORD` | `0000` | Database password |

Set them however you prefer. bash/zsh:

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=nequi
export DB_USER=postgres
export DB_PASSWORD=0000
```

Windows PowerShell:

```powershell
$env:DB_HOST="localhost"
$env:DB_PORT="5432"
$env:DB_NAME="nequi"
$env:DB_USER="postgres"
$env:DB_PASSWORD="0000"
```

Or inline, for a single run:

```bash
DB_PASSWORD=secret ./mvnw spring-boot:run
```

### Run the application

Option 1 — with the Spring Boot Maven plugin:

```bash
./mvnw spring-boot:run
```

Option 2 — build the executable jar and run it:

```bash
./mvnw clean package
java -jar target/epam-nequi-technical-test-0.0.1-SNAPSHOT.jar
```

Either way the application listens on **`http://localhost:8080`**.

### Verify it is running

```bash
curl -s http://localhost:8080/api/v1/franchises
```

On a fresh database this returns `[]`.

### Stopping

Stop the application with **Ctrl+C** in the terminal where it runs. Unlike the Docker setup, a locally installed PostgreSQL keeps its data: the `nequi` database survives restarts (re-applying the schema script is what resets it).

## API examples

All endpoints are served at base URL **`http://localhost:8080`**, request and response bodies are **`application/json`**, error responses use **`application/problem+json`** (RFC 7807). Creating endpoints respond **`201`** with the created resource in the body only (the id is in the body; no `Location` header is emitted), and the listing endpoints are **not paginated** (an empty result is `[]`). See [`openapi.yaml`](openapi.yaml) for the full contract.

### Quick check

```bash
curl -s http://localhost:8080/api/v1/franchises
```

On a fresh database this returns `[]` with `200 OK`.

### Franchises

#### Create a franchise

Registers a new franchise in the system.

```bash
curl -s -X POST http://localhost:8080/api/v1/franchises \
  -H "Content-Type: application/json" \
  -d '{"name": "Éxito"}'
```

`201 Created` — note the returned `id`, used below as `{franchiseId}`:

```json
{"id": 1, "name": "Éxito"}
```

#### List all franchises

Returns every registered franchise.

```bash
curl -s http://localhost:8080/api/v1/franchises
```

`200 OK`:

```json
[{"id": 1, "name": "Éxito"}]
```

#### Rename a franchise

Replaces the name of an existing franchise (PUT: the single mandatory field is fully replaced; a blank name is rejected with `400`).

```bash
curl -s -X PUT http://localhost:8080/api/v1/franchises/1 \
  -H "Content-Type: application/json" \
  -d '{"name": "Alkasto"}'
```

`200 OK` with the updated representation (`404` when the franchise does not exist):

```json
{"id": 1, "name": "Alkasto"}
```

#### Top-stock product of every branch of a franchise

Report of the product with the highest stock of each branch of the franchise; each row carries the branch id and branch name explicitly.

```bash
curl -s http://localhost:8080/api/v1/franchises/1/top-stock-products
```

`200 OK` — one row per branch that has products (`404` when the franchise does not exist, `[]` when there is nothing to report):

```json
[
  {
    "branchId": 1,
    "branchName": "Centro",
    "productId": 1,
    "productName": "Leche",
    "stock": 40
  },
  {
    "branchId": 2,
    "branchName": "Norte",
    "productId": 5,
    "productName": "Pan",
    "stock": 25
  }
]
```

### Branches

#### Create a branch

Adds a branch to an existing franchise. The owning franchise travels in the body as `franchiseId` (the resource is not nested under the franchise path).

```bash
curl -s -X POST http://localhost:8080/api/v1/branches \
  -H "Content-Type: application/json" \
  -d '{"franchiseId": 1, "name": "Centro"}'
```

`201 Created` — note the returned `id`, used below as `{branchId}`:

```json
{"id": 1, "franchiseId": 1, "name": "Centro"}
```

#### List branches

Returns all branches, or only those of one franchise when `franchiseId` is provided.

```bash
curl -s "http://localhost:8080/api/v1/branches?franchiseId=1"
```

`200 OK`:

```json
[{"id": 1, "franchiseId": 1, "name": "Centro"}]
```

#### Rename a branch

Replaces the name of an existing branch (blank name → `400`, unknown branch → `404`).

```bash
curl -s -X PUT http://localhost:8080/api/v1/branches/1 \
  -H "Content-Type: application/json" \
  -d '{"name": "Centro Comercial"}'
```

`200 OK`:

```json
{"id": 1, "franchiseId": 1, "name": "Centro Comercial"}
```

### Products

#### Create a product

Adds a product to a branch. Only `branchId` is required: the branch already determines the franchise. `stock` must be zero or positive.

```bash
curl -s -X POST http://localhost:8080/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{"branchId": 1, "name": "Leche", "stock": 40}'
```

`201 Created` — note the returned `id`, used below as `{productId}`:

```json
{"id": 1, "branchId": 1, "name": "Leche", "stock": 40}
```

#### List products

Returns all products, optionally filtered by `branchId`, by `franchiseId`, or by both — when both are sent the filter is their **intersection** (products of that franchise **AND** that branch).

```bash
curl -s "http://localhost:8080/api/v1/products?branchId=1&franchiseId=1"
```

`200 OK`:

```json
[{"id": 1, "branchId": 1, "name": "Leche", "stock": 40}]
```

#### Update product stock

Replaces the stock of an existing product (negative stock → `400`, unknown product → `404`).

```bash
curl -s -X PUT http://localhost:8080/api/v1/products/1/stock \
  -H "Content-Type: application/json" \
  -d '{"stock": 55}'
```

`200 OK`:

```json
{"id": 1, "branchId": 1, "name": "Leche", "stock": 55}
```

#### Rename a product

Replaces the name of an existing product; the stock is not touched here (blank name → `400`, unknown product → `404`).

```bash
curl -s -X PUT http://localhost:8080/api/v1/products/1 \
  -H "Content-Type: application/json" \
  -d '{"name": "Leche entera"}'
```

`200 OK`:

```json
{"id": 1, "branchId": 1, "name": "Leche entera", "stock": 55}
```

#### Delete a product

Deletes an existing product (unknown product → `404`).

```bash
curl -s -i -X DELETE http://localhost:8080/api/v1/products/1
```

`204 No Content` with an empty body.

### Error example

Validation failures come back as `application/problem+json` with an `errors[]` array listing each offending field. For example, creating a product with a blank name:

```bash
curl -s -X POST http://localhost:8080/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{"branchId": 1, "name": "", "stock": 10}'
```

`400 Bad Request`:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "The request body contains invalid fields",
  "instance": "/api/v1/products",
  "errors": [
    {"field": "name", "message": "Product name must not be blank"}
  ]
}
```