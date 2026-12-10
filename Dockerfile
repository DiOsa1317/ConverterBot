FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/target/EchoBot.jar app.jar

RUN mkdir -p /app/config /app/data

ENTRYPOINT ["java", "-Xms64m", "-Xmx384m", "-jar", "app.jar"]