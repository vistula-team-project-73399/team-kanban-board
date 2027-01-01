# Stage 1: build the jar
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn -q -B -DskipTests package

# Stage 2: run it on a small Java image
FROM eclipse-temurin:17-jre
RUN useradd --system app
USER app
COPY --from=build /build/target/kanban-0.0.1-SNAPSHOT.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-XX:+UseSerialGC", "-Xss512k", "-jar", "/app.jar"]
