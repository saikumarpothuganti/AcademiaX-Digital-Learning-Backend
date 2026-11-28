# Multi-stage build for eureka-server (Docker context: backend repository root)
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app

COPY pom.xml .
COPY eureka-server/pom.xml eureka-server/
COPY api-gateway/pom.xml api-gateway/
COPY auth-service/pom.xml auth-service/
COPY course-service/pom.xml course-service/
COPY enrollment-service/pom.xml enrollment-service/
COPY payment-service/pom.xml payment-service/

RUN mvn -pl eureka-server -am dependency:go-offline -B

COPY eureka-server/src eureka-server/src
RUN mvn -pl eureka-server package -DskipTests -B

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN groupadd -r spring && useradd -r -g spring spring
USER spring:spring

COPY --from=builder /app/eureka-server/target/*.jar app.jar

ENV JAVA_OPTS="-XX:MaxRAMPercentage=55.0 -XX:+UseContainerSupport"
EXPOSE 8761

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
