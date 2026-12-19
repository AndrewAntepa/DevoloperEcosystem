FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace
COPY . .
RUN mvn -B -ntp -pl app -am clean package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
RUN addgroup -S ecosystem && adduser -S -G ecosystem ecosystem
COPY --from=build --chown=ecosystem:ecosystem \
    /workspace/app/target/app-0.1.0-SNAPSHOT.jar /app/app.jar

USER ecosystem
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
