# Builds an image for one module. Compose passes APP=gatekeeper or APP=service.
# Build the JARs first with:  ./mvnw clean verify

# Base image: Java 21 runtime only (no compiler). The digest pins the exact image.
FROM eclipse-temurin:21-jre@sha256:d77e090ae1f6970c047b443c6f0a6c1358b0426d44432bb5a7753408cd43de0d

ARG APP
WORKDIR /app
COPY ${APP}/target/${APP}.jar app.jar

# Run as an ordinary user, not as the administrator (root).
USER 10001

ENTRYPOINT ["java", "-jar", "app.jar"]
