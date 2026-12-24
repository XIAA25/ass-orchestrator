# Build stage: compiles every module and packages the Spring Boot jar.
# Tests are not run here; they run in CI / locally with Testcontainers, which needs Docker.
FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS builder
WORKDIR /build
COPY . .
RUN mvn -B clean package -DskipTests

# Runtime stage: JRE only, non-root user.
# Digests point at multi-architecture indexes, so the image builds on x86-64 and ARM64 hosts alike.
FROM eclipse-temurin:21-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b
WORKDIR /app
# pg_dump makes the admin's backup. Not older than the database's version in the stack repository's docker-compose.yml.
RUN apt-get update \
  && apt-get install -y --no-install-recommends postgresql-client-18 \
  && rm -rf /var/lib/apt/lists/*
RUN useradd -r -u 1001 -g root appuser
COPY --from=builder --chown=appuser:root /build/asso-application/target/asso-application.jar /app/app.jar
USER appuser
EXPOSE 8080
# Exit on memory exhaustion so Docker's restart policy can restart the container.
ENTRYPOINT ["java", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
