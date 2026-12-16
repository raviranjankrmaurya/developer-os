# Multi-stage Dockerfile for Raviranjan.OS Spring Boot Backend

# Stage 1: Build JAR with Maven & Java 21
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace

COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests -Dmaven.test.skip=true

# Stage 2: Minimal Java 21 JRE Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=builder /workspace/target/*.jar app.jar

EXPOSE 8080
# The profile comes from SPRING_PROFILES_ACTIVE, not from here. Hard-coding `dev` overrode the
# environment variable (a -D system property outranks an env var in Spring's precedence), which
# would silently run production with the development security settings.
ENTRYPOINT ["java", "-jar", "app.jar"]
