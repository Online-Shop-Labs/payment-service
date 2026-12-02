
# ============================================================
# CARTNOVA PAYMENT SERVICE - MULTI-STAGE DOCKER BUILD
# Java 17 + Spring Boot + Gradle
# ============================================================

# Build stage
FROM gradle:8.14-jdk17 AS build

WORKDIR /workspace

COPY . .

RUN gradle --no-daemon clean test bootJar

# Runtime stage
FROM eclipse-temurin:17-jre

WORKDIR /app

RUN groupadd --system --gid 10001 appgroup \
    && useradd --system --uid 10001 \
       --gid appgroup --no-create-home appuser

COPY --from=build --chown=10001:10001 \
    /workspace/build/libs/payment-service-1.0.0.jar \
    /app/app.jar

USER 10001:10001

EXPOSE 8082

HEALTHCHECK --interval=30s --timeout=5s \
    --start-period=40s --retries=3 \
    CMD ["java", "-version"]

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
