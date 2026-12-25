# PRODUCTION IMAGE: the website and the backend in one container, so there is one web address
# (no cross-origin rules, and the live stream and chat socket just work).
# Local development still uses docker-compose.yml with backend/Dockerfile and the Vite dev server.

# ---- 1. build the website ----
FROM node:22-slim AS web
WORKDIR /build/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# ---- 2. build the backend, with the website inside it ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY backend/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY backend/src ./src
COPY --from=web /build/frontend/dist ./src/main/resources/static
RUN mvn -q -B -DskipTests package

# ---- 3. run ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home appuser
USER appuser
COPY --from=build /build/target/dinecentral-backend-*.jar app.jar
# Sized for a 512 MB free instance: the rest of the memory is needed by the small AI model (native memory).
ENV JAVA_TOOL_OPTIONS="-Xmx200m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k -XX:ReservedCodeCacheSize=64m -XX:MaxMetaspaceSize=160m"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
