# Multi-Stage Dockerfile for AgentGuard Backend & Security Operations Dashboard
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Add non-root user for security
RUN addgroup -S agentguard && adduser -S agentguard -G agentguard
USER agentguard

COPY --from=builder /app/target/agentguard-backend-1.0.0-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
