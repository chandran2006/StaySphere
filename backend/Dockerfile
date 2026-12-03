# ── Stage 1: build ──────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Copy Maven wrapper and pom first (layer-cache dependencies)
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -q

# Copy source and build, skipping tests (tests need Oracle/H2 at runtime)
COPY src ./src
RUN ./mvnw package -DskipTests -q

# ── Stage 2: runtime ─────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre
WORKDIR /app

# Deterministic name: matches pom.xml artifactId-version
COPY --from=build /app/target/backend-0.0.1-SNAPSHOT.jar app.jar

# Render injects PORT; Spring reads ${PORT:${SERVER_PORT:8080}}
EXPOSE 8080

ENTRYPOINT ["java", "-Dspring.profiles.active=demo", "-jar", "app.jar"]
