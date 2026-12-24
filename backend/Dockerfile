# Multi-stage so the shipped image carries a JRE, not the whole JDK and
# Maven cache. Matters on Render's free tier, which has 512 MB of RAM.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Dependencies first, so a source-only change does not re-download Maven.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src ./src
RUN ./mvnw -B clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app

# Never run as root.
RUN useradd --system --uid 1001 pishon
USER pishon

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

# MaxRAMPercentage keeps the heap inside the container limit; without it the
# JVM sizes against the host and gets OOM-killed on a small instance.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+UseSerialGC", "-jar", "app.jar"]
