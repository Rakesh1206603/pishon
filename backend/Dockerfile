# Uses the official Maven image rather than the Maven wrapper. The wrapper has
# to download Maven itself at build time, which is one more network call that
# can fail; this image already has it.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
COPY src ./src

# Built in one step. An earlier version ran dependency:go-offline first to cache
# layers, but that goal resolves provided- and optional-scoped artifacts badly
# with Spring Boot and fails the build for no real benefit here.
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app

# Never run as root.
RUN useradd --system --uid 1001 pishon
USER pishon

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

# MaxRAMPercentage keeps the heap inside the container limit; without it the
# JVM sizes against the host and gets OOM-killed on Render's 512 MB instance.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+UseSerialGC", "-jar", "app.jar"]
