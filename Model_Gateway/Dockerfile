# Build stage. Dependencies are resolved in their own layer so that a source
# change does not re-download the world on every rebuild.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
COPY gateway-common/pom.xml        gateway-common/
COPY gateway-capabilities/pom.xml  gateway-capabilities/
COPY gateway-auth/pom.xml          gateway-auth/
COPY gateway-provider/pom.xml      gateway-provider/
COPY gateway-token/pom.xml         gateway-token/
COPY gateway-rate-limit/pom.xml    gateway-rate-limit/
COPY gateway-health/pom.xml        gateway-health/
COPY gateway-routing/pom.xml       gateway-routing/
COPY gateway-observability/pom.xml gateway-observability/
COPY provider-openai/pom.xml       provider-openai/
COPY provider-anthropic/pom.xml    provider-anthropic/
COPY provider-gemini/pom.xml       provider-gemini/
COPY provider-bedrock/pom.xml      provider-bedrock/
COPY provider-azure-openai/pom.xml provider-azure-openai/
COPY provider-vllm/pom.xml         provider-vllm/
COPY provider-ollama/pom.xml       provider-ollama/
COPY gateway-api/pom.xml           gateway-api/
COPY integration-tests/pom.xml     integration-tests/

RUN mvn -B -q dependency:go-offline -DskipTests || true

COPY . .
# Integration tests need a Docker daemon, which is not available inside the
# build. They run in CI, on the host, via the integration-tests profile.
RUN mvn -B -q clean package -DskipTests

# Runtime stage: JRE only, no build tooling, no source.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Unprivileged. This process holds every vendor credential in the organisation;
# there is no reason for it to be able to write anywhere it does not need to.
RUN addgroup -S gateway && adduser -S -G gateway gateway

COPY --from=build /build/gateway-api/target/gateway-api-*-exec.jar app.jar
RUN chown gateway:gateway /app/app.jar
USER gateway

EXPOSE 8081

# MaxRAMPercentage rather than a fixed heap: the container memory limit is set
# by the orchestrator, and a hardcoded -Xmx either wastes the limit or exceeds it.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseZGC -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8081/actuator/health/readiness || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
