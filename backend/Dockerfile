# MULTI-STAGE BUILD: stage 1 has the heavy tools (JDK + Maven) to compile;
# stage 2 keeps only the JRE and the finished jar. Smaller, safer final image.

# ---- Stage 1: build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
# Copy pom first: Docker caches this layer, so dependencies only re-download when pom.xml changes.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- Stage 2: run ----
FROM eclipse-temurin:21-jre
WORKDIR /app
# Don't run as root inside the container.
RUN useradd --system --no-create-home appuser
USER appuser
COPY --from=build /build/target/dinecentral-backend-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
