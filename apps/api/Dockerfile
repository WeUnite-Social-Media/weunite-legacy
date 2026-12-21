FROM maven:3.9.5-eclipse-temurin-17 AS dev

WORKDIR /workspace

EXPOSE 8080

CMD ["mvn", "spring-boot:run", "-Dspring-boot.run.fork=true"]

FROM maven:3.9.5-eclipse-temurin-17 AS builder

WORKDIR /workspace

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre

RUN groupadd --system spring && useradd --system --gid spring spring

WORKDIR /app
RUN chown spring:spring /app

COPY --from=builder --chown=spring:spring /workspace/target/*-SNAPSHOT.jar app.jar

USER spring:spring

# The runtime image is the production image. Override with -e SPRING_PROFILES_ACTIVE=... if needed.
ENV SPRING_PROFILES_ACTIVE=prod

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
