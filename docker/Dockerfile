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

# No HEALTHCHECK is defined: the app has no actuator/health endpoint (no
# spring-boot-starter-actuator dependency) and the base image ships no curl
# or wget, so any check would be a guess. Add one only after exposing a
# health endpoint or installing a probing tool deliberately.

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

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]