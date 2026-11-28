# Multi-stage build for payment-service (Docker context: backend repository root)
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app

COPY pom.xml .
COPY eureka-server/pom.xml eureka-server/
COPY api-gateway/pom.xml api-gateway/
COPY auth-service/pom.xml auth-service/
COPY course-service/pom.xml course-service/
COPY enrollment-service/pom.xml enrollment-service/
COPY payment-service/pom.xml payment-service/

RUN mvn -pl payment-service -am dependency:go-offline -B

COPY payment-service/src payment-service/src
RUN mvn -pl payment-service package -DskipTests -B

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN groupadd -r spring && useradd -r -g spring spring
USER spring:spring

COPY --from=builder /app/payment-service/target/*.jar app.jar

ENV JAVA_OPTS="-XX:MaxRAMPercentage=55.0 -XX:+UseContainerSupport"
EXPOSE 8084

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
