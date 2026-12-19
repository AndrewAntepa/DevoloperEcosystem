FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace
COPY . .
RUN mvn -B -ntp -pl app -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
RUN addgroup -S ecosystem && adduser -S ecosystem -G ecosystem
COPY --from=build --chown=ecosystem:ecosystem \
    /workspace/app/target/app-0.1.0-SNAPSHOT.jar /app/app.jar

USER ecosystem
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
