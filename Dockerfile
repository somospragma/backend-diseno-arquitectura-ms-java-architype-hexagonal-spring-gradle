# syntax=docker/dockerfile:1
# --- Stage 1: build ---
# Build sobre glibc (Ubuntu 22.04): los plugins nativos de protoc/grpc-java no corren en musl (Alpine).
FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /workspace

COPY gradlew ./
COPY gradle ./gradle
COPY settings.gradle.kts build.gradle.kts gradle.properties lombok.config ./
COPY domain ./domain
COPY infrastructure ./infrastructure
COPY application ./application
# XSD de ISO 20022 (y contratos BIAN): el modulo iso20022 los copia al classpath desde contracts/.
COPY contracts ./contracts

RUN chmod +x gradlew && ./gradlew :application:app-service:bootJar --no-daemon

# --- Stage 2: runtime (non-root) ---
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Aplica los parches de seguridad de Alpine publicados despues de la imagen base (Trivy HIGH/CRITICAL).
RUN apk upgrade --no-cache

RUN addgroup -S app && adduser -S app -G app
COPY --from=build /workspace/application/app-service/build/libs/*.jar app.jar
USER app

EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["java", "-jar", "app.jar"]
