# Stage 1: build the jar with Maven
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src src
# Tests run in CI. They need Docker, which is not available inside this build.
RUN mvn -B package -DskipTests

# Stage 2: run it on a smaller image that has no compiler or Maven
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/refrun.jar app.jar
USER nobody
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
