# syntax=docker/dockerfile:1
#
# Multi-stage build for epam-nequi-technical-test (Spring Boot 4.2 / Java 21, WebFlux + R2DBC).
#
# BUILD CONTEXT IS THE PROJECT ROOT, not this folder. Run from the project root:
#
#   docker build -f docker/Dockerfile -t epam-nequi-technical-test .
#
# The build needs pom.xml, src/, mvnw, mvnw.cmd and .mvn/ from the root context.

# ---------------------------------------------------------------------------
# Stage 1: builder — compile and package the executable jar with the Maven wrapper.
# eclipse-temurin:21-jdk is the official Temurin JDK 21 image (Debian-based,
# actively published tag) and matches the JDK 21 runtime mandated for this app.
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /build

# Dependency pre-fetch: copying the wrapper + pom first lets Docker reuse this
# layer across source-only changes. The wrapper downloads Maven itself at
# runtime, so .mvn/wrapper/maven-wrapper.properties must be present here.
COPY .mvn/ .mvn/
COPY mvnw mvnw.cmd ./
RUN ./mvnw -B -q dependency:go-offline

# Now compile the application.
COPY src/ src/
RUN ./mvnw -B -q clean package -DskipTests

# ---------------------------------------------------------------------------
# Stage 2: runtime — hold the jar only and run it as a non-root user.
# eclipse-temurin:21-jre is the official slim JRE 21 image; there is no
# maintained alpine JRE variant for Temurin 21, so Debian slim is the smallest
# supported official choice.
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre AS runtime

# Install curl as the healthcheck probe tool. eclipse-temurin:21-jre (Debian
# slim) ships neither curl nor wget, so the tool is installed deliberately in
# one layer (before copying the jar, so source changes do not invalidate the
# apt cache) and the apt lists are removed afterwards to keep the layer small.
# The install runs as root (before USER app); curl works fine as user `app`.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

RUN groupadd --system --gid 1001 app \
    && useradd --system --uid 1001 --gid app --create-home --home-dir /app app

WORKDIR /app
COPY --from=builder --chown=app:app /build/target/epam-nequi-technical-test-0.0.1-SNAPSHOT.jar /app/app.jar

USER app
EXPOSE 8080

# Runtime JVM tuning: override with `docker run -e JAVA_OPTS="..."`.
ENV JAVA_OPTS=""

# Production DB config via environment (see application.yaml):
# DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD.

# Container healthcheck: probes GET http://localhost:8080/actuator/health
# inside the container. The app exposes only the `health` and `info`
# Actuator endpoints over HTTP (see application.yaml), and /actuator/health
# returns 200 with {"status":"UP"} when healthy; `curl -f` fails on any
# non-2xx/3xx status. start-period=40s covers JVM startup and DB connection
# before failures are counted; 3 consecutive failed probes mark the
# container unhealthy.
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]