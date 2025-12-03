# syntax=docker/dockerfile:1.4

# === Build stage with Java 23 ===
FROM --platform=$BUILDPLATFORM maven:3.9.9-eclipse-temurin-23 AS builder
WORKDIR /workdir/server

# Copy pom.xml first for dependency caching
COPY pom.xml .
RUN mvn dependency:go-offline

# Copy source and build with Java 23
COPY src ./src
RUN mvn package -DskipTests

# === Dev environment stage ===
FROM builder AS dev-envs
RUN apt-get update && apt-get install -y --no-install-recommends git \
    && rm -rf /var/lib/apt/lists/*
RUN useradd -s /bin/bash -m vscode \
    && groupadd -r docker \
    && usermod -aG docker vscode
CMD ["mvn", "spring-boot:run"]

# === Prepare production stage ===
FROM builder AS prepare-production
WORKDIR /workdir/server/target/dependency
RUN mkdir -p /workdir/server/target/dependency \
    && jar -xf ../*.jar

# === Final runtime image with Java 23 ===
FROM eclipse-temurin:23-jre-alpine

# Set Java 23 optimized JVM options
ENV JAVA_OPTS="-XX:+UseZGC -XX:+UseStringDeduplication -XX:MaxRAMPercentage=75.0"

EXPOSE 8080
VOLUME /tmp
ARG DEPENDENCY=/workdir/server/target/dependency
COPY --from=prepare-production ${DEPENDENCY}/BOOT-INF/lib /app/lib
COPY --from=prepare-production ${DEPENDENCY}/META-INF /app/META-INF
COPY --from=prepare-production ${DEPENDENCY}/BOOT-INF/classes /app
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -cp app:app/lib/* com.company.project.Application"]
