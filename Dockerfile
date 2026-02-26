# =============================================================
#  Taamsha Village Portal — Production Dockerfile
#  Strategy: Multi-stage build
#    Stage 1 (builder) : Maven build on JDK 21
#    Stage 2 (runtime) : Lean JRE 21 image, non-root user
#
#  Build command  : docker build -t taamsha-portal:latest .
#  Run command    : docker run -p 8080:8080 \
#                     -e DB_URL=jdbc:postgresql://db:5432/taamsha_db \
#                     -e DB_USERNAME=taamsha_user \
#                     -e DB_PASSWORD=secret \
#                     -e JWT_SECRET=your-256-bit-secret \
#                     taamsha-portal:latest
# =============================================================

# ─────────────────────────────────────────────────────────────
#  STAGE 1: Build
# ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

LABEL maintainer="Taamsha Portal Team <admin@taamsha.in>"
LABEL description="Build stage for Taamsha Village Portal Spring Boot application"

WORKDIR /build

# Copy dependency manifests first — Docker layer caches this
# so mvn dependency:go-offline is skipped on code-only changes
COPY pom.xml .
COPY .mvn/ .mvn/
COPY mvnw .

# Make the Maven wrapper executable
RUN chmod +x mvnw

# Pre-download all dependencies (cached as a separate layer)
RUN ./mvnw dependency:go-offline -B --no-transfer-progress

# Copy the full source tree
COPY src/ src/

# Build: skip tests here (run in CI separately), produce a single fat JAR
RUN ./mvnw package -DskipTests -B --no-transfer-progress

# Extract the layered JAR for optimized Docker layer caching on re-deploys.
# Spring Boot 3.x supports layered JAR extraction out of the box.
RUN mkdir -p /build/extracted \
 && java -Djarmode=layertools -jar target/*.jar extract --destination /build/extracted

# ─────────────────────────────────────────────────────────────
#  STAGE 2: Runtime (lean image — ~80 MB vs ~350 MB with JDK)
# ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

# ── Security: non-root user ───────────────────────────────────
RUN addgroup --system --gid 1001 taamsha \
 && adduser  --system --uid 1001 --ingroup taamsha --no-create-home taamsha

WORKDIR /app

# ── Layered JAR copy (most-to-least stable layers for cache efficiency)
COPY --from=builder --chown=taamsha:taamsha /build/extracted/dependencies/          ./
COPY --from=builder --chown=taamsha:taamsha /build/extracted/spring-boot-loader/    ./
COPY --from=builder --chown=taamsha:taamsha /build/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=taamsha:taamsha /build/extracted/application/           ./

# ── Health check (Actuator /api/actuator/health) ──────────────
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/api/actuator/health | grep -q '"status":"UP"' || exit 1

# ── Runtime configuration ──────────────────────────────────────
# All sensitive values injected via -e / docker-compose env_file
ENV JAVA_OPTS="-XX:+UseContainerSupport \
               -XX:MaxRAMPercentage=75.0 \
               -XX:+UseG1GC \
               -XX:+UseStringDeduplication \
               -Djava.security.egd=file:/dev/./urandom \
               -Dfile.encoding=UTF-8 \
               -Duser.timezone=Asia/Kolkata"

ENV SERVER_PORT=8080
ENV SPRING_PROFILES_ACTIVE=prod

EXPOSE 8080

USER taamsha

# ── Entry point (exec form — proper signal propagation) ───────
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
