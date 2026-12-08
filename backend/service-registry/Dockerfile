# Multi-stage Dockerfile for Eureka Service Registry (Port 8761)
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build

COPY pom.xml .
COPY realtime-outbox/pom.xml realtime-outbox/
COPY service-registry/pom.xml service-registry/
COPY api-gateway/pom.xml api-gateway/
COPY auth-user-service/pom.xml auth-user-service/
COPY catalog-table-service/pom.xml catalog-table-service/
COPY booking-order-service/pom.xml booking-order-service/

COPY service-registry/src service-registry/src
RUN mvn clean package -pl service-registry -am -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
COPY --from=builder /build/service-registry/target/*.jar app.jar

ENV SERVER_PORT=8761
EXPOSE 8761

ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
