FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --create-home appuser \
    && mkdir -p /app /var/lib/veltrizkart/product-images \
    && chown -R appuser:appuser /app /var/lib/veltrizkart

WORKDIR /app
COPY --from=build --chown=appuser:appuser /workspace/target/*.jar /app/app.jar

USER appuser
EXPOSE 8081
VOLUME ["/var/lib/veltrizkart/product-images"]
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
  CMD sh -c 'curl --fail --silent "http://127.0.0.1:${PORT:-8081}/actuator/health" || exit 1'

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
