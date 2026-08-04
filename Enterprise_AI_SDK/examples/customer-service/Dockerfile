# Multi-stage: the build toolchain never reaches the runtime image.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Copy the POMs first so dependency resolution is cached independently of source
# changes — a source-only edit then rebuilds in seconds rather than re-downloading.
COPY pom.xml .
COPY sdk-core/pom.xml sdk-core/
COPY sdk-autoconfigure/pom.xml sdk-autoconfigure/
COPY sdk-starter/pom.xml sdk-starter/
COPY examples/customer-service/pom.xml examples/customer-service/
RUN mvn -B -q dependency:go-offline -DskipTests || true

COPY . .
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Never run application code as root.
RUN addgroup -S app && adduser -S -G app app
USER app

COPY --from=build --chown=app:app /build/examples/customer-service/target/*.jar app.jar

EXPOSE 8080

# Container-aware heap sizing; the JVM default assumes it owns the host.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseContainerSupport"

HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
