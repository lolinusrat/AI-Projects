# syntax=docker/dockerfile:1

# ---------------------------------------------------------------------------
# Build
# ---------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Poms first, so the dependency layer is cached and only re-resolved when a pom
# changes. Without this every source edit re-downloads the world.
COPY pom.xml .
COPY runtime-common/pom.xml        runtime-common/
COPY runtime-cache/pom.xml         runtime-cache/
COPY runtime-prompt/pom.xml        runtime-prompt/
COPY runtime-policy/pom.xml        runtime-policy/
COPY runtime-retrieval/pom.xml     runtime-retrieval/
COPY runtime-guardrails/pom.xml    runtime-guardrails/
COPY runtime-inference/pom.xml     runtime-inference/
COPY runtime-evaluation/pom.xml    runtime-evaluation/
COPY runtime-usage/pom.xml         runtime-usage/
COPY runtime-events/pom.xml        runtime-events/
COPY runtime-observability/pom.xml runtime-observability/
COPY runtime-security/pom.xml      runtime-security/
COPY runtime-orchestration/pom.xml runtime-orchestration/
COPY runtime-api/pom.xml           runtime-api/
COPY integration-tests/pom.xml     integration-tests/
RUN mvn -B -q dependency:go-offline -DexcludeArtifactIds=runtime-common || true

COPY . .
# Tests run in CI, not in the image build: a container build is the wrong place
# to discover a failing test, and Testcontainers needs a Docker socket.
RUN mvn -B -q clean package -DskipTests

# ---------------------------------------------------------------------------
# Runtime
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S runtime && adduser -S runtime -G runtime \
    && apk add --no-cache curl

WORKDIR /app

# The classifier artifact. The plain jar is the one other modules compile
# against; this is the executable one.
COPY --from=build /build/runtime-api/target/runtime-api-*-app.jar app.jar
RUN chown -R runtime:runtime /app
USER runtime

EXPOSE 8081

# Liveness only. Readiness depends on the Model Gateway, and a container
# healthcheck that fails on a gateway outage would restart the whole fleet
# during an incident the restarts cannot fix.
HEALTHCHECK --interval=15s --timeout=3s --start-period=30s --retries=3 \
  CMD curl -fs http://localhost:8081/v1/health || exit 1

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseZGC -XX:+ZGenerational"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
