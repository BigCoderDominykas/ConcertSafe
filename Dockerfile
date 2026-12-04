# Two-stage build: stage 1 compiles the app with the JDK, stage 2 runs it on a smaller JRE image.

# ---- Stage 1: build the jar ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
# Copy the Maven files first, so dependencies are downloaded once and cached between builds.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src src
# Tests are not run here: they need Docker (Testcontainers). Run them on the host with ./mvnw test.
RUN ./mvnw -q -B package -DskipTests

# ---- Stage 2: run the jar ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/concertsafe-*.jar app.jar
EXPOSE 8080
# All configuration (database, JWT secret) comes from environment variables, see compose.yaml.
ENTRYPOINT ["java", "-jar", "app.jar"]
