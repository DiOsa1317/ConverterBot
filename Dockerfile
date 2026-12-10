FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/EchoBot.jar app.jar

RUN mkdir -p /app/config /app/data

ENTRYPOINT ["java", "-Xms64m", "-Xmx384m", "-jar", "app.jar"]