# Stage 1: Build shadow JAR
FROM eclipse-temurin:17-jdk-jammy AS builder

WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
COPY src ./src

RUN chmod +x gradlew && ./gradlew shadowJar --no-daemon

# Stage 2: Slim runtime with native DB CLI tools
FROM eclipse-temurin:17-jre-jammy

RUN apt-get update && apt-get install -y --no-install-recommends \
        default-mysql-client \
        postgresql-client \
        sqlite3 \
        ca-certificates \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --from=builder /workspace/build/libs/dbbackup.jar /app/dbbackup.jar
COPY config/dbbackup.yaml /app/config/dbbackup.yaml

RUN mkdir -p /app/backups /app/logs

ENTRYPOINT ["java", "-jar", "/app/dbbackup.jar"]
CMD ["--help"]
