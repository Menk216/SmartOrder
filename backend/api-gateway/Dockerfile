# Multi-stage Dockerfile for API Gateway Service (Port 8080)
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build

COPY pom.xml .
COPY realtime-outbox/pom.xml realtime-outbox/
COPY service-registry/pom.xml service-registry/
COPY api-gateway/pom.xml api-gateway/
COPY auth-user-service/pom.xml auth-user-service/
COPY catalog-table-service/pom.xml catalog-table-service/
COPY booking-order-service/pom.xml booking-order-service/

COPY api-gateway/src api-gateway/src
RUN mvn clean package -pl api-gateway -am -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=builder /build/api-gateway/target/*.jar app.jar

ENV SERVER_PORT=8080
EXPOSE 8080

ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
