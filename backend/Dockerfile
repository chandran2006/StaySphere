# ── Stage 1: build ──────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Copy Maven wrapper and pom first (layer-cache dependencies)
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -q

# Copy source and build, skipping tests: the integration tests start their own
# in-memory MongoDB and are run in CI / locally, not inside the image build.
COPY src ./src
RUN ./mvnw package -DskipTests -q

# ── Stage 2: runtime ─────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre
WORKDIR /app

# Deterministic name: matches pom.xml artifactId-version
COPY --from=build /app/target/backend-0.0.1-SNAPSHOT.jar app.jar

# Render injects PORT; Spring reads ${PORT:${SERVER_PORT:8080}}
EXPOSE 8080

# The active profile comes from SPRING_PROFILES_ACTIVE (mongodb in Render), so
# the container always uses the MongoDB configuration it is deployed with.
ENTRYPOINT ["java", "-jar", "app.jar"]
